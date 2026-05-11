package usecases.service;

import core.model.Coupon;
import core.model.CouponCode;
import core.model.CouponRedemption;
import core.model.Country;
import core.model.CurrentUses;
import core.model.MaxUses;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import usecases.api.RedeemCouponCommand;
import usecases.api.RedeemCouponResult;
import usecases.exception.AlreadyRedeemedByUserException;
import usecases.exception.CountryNotAllowedException;
import usecases.exception.CouponExhaustedException;
import usecases.exception.CouponNotFoundException;
import usecases.exception.GeolocationUnavailableException;
import usecases.spi.CouponRedemptionSpiPort;
import usecases.spi.CouponSpiPort;
import usecases.spi.DuplicateRedemptionException;
import usecases.spi.GeolocationSpiPort;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class RedeemCouponServiceTest {

    private static final String CODE = "WIOSNA";
    private static final String USER = "user-42";
    private static final String IP = "203.0.113.10";
    private static final String COUNTRY = "PL";
    private static final Instant FIXED_INSTANT = Instant.parse("2026-05-11T10:15:30Z");

    @Mock
    private CouponSpiPort couponSpiPort;

    @Mock
    private CouponRedemptionSpiPort redemptionSpiPort;

    @Mock
    private GeolocationSpiPort geolocationSpiPort;

    private RedeemCouponService service;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);
        service = new RedeemCouponService(couponSpiPort, redemptionSpiPort, geolocationSpiPort, fixedClock);
    }

    @Test
    void givenUnknownCodeWhenRedeemThenThrowsCouponNotFoundException() {
        // given
        given(couponSpiPort.findByCode(any())).willReturn(Optional.empty());

        // when / then
        assertThatThrownBy(() -> service.redeem(command()))
            .isInstanceOf(CouponNotFoundException.class)
            .hasMessageContaining(CODE);

        then(couponSpiPort).should(never()).incrementUsesAtomically(any());
        then(redemptionSpiPort).should(never()).save(any());
    }

    @Test
    void givenExhaustedCouponWhenRedeemThenThrowsCouponExhaustedException() {
        // given
        Coupon exhausted = exhaustedCoupon();
        given(couponSpiPort.findByCode(any())).willReturn(Optional.of(exhausted));

        // when / then
        assertThatThrownBy(() -> service.redeem(command()))
            .isInstanceOf(CouponExhaustedException.class);

        then(couponSpiPort).should(never()).incrementUsesAtomically(any());
        then(redemptionSpiPort).should(never()).save(any());
    }

    @Test
    void givenAtomicUpdateReturnsFalseWhenRedeemThenThrowsCouponExhaustedException() {
        // given
        Coupon available = freshCoupon();
        given(couponSpiPort.findByCode(any())).willReturn(Optional.of(available));
        given(geolocationSpiPort.resolveCountry(any())).willReturn(Country.of(COUNTRY));
        given(redemptionSpiPort.existsByCodeAndUserId(any(), any())).willReturn(false);
        given(couponSpiPort.incrementUsesAtomically(any())).willReturn(false);

        // when / then
        assertThatThrownBy(() -> service.redeem(command()))
            .isInstanceOf(CouponExhaustedException.class);

        then(redemptionSpiPort).should(never()).save(any());
    }

    @Test
    void givenMismatchedCountryWhenRedeemThenThrowsCountryNotAllowedException() {
        // given
        Coupon available = freshCoupon();
        given(couponSpiPort.findByCode(any())).willReturn(Optional.of(available));
        given(geolocationSpiPort.resolveCountry(any())).willReturn(Country.of("DE"));

        // when / then
        assertThatThrownBy(() -> service.redeem(command()))
            .isInstanceOf(CountryNotAllowedException.class);

        then(couponSpiPort).should(never()).incrementUsesAtomically(any());
        then(redemptionSpiPort).should(never()).save(any());
    }

    @Test
    void givenAlreadyRedeemedByUserWhenRedeemThenThrowsAlreadyRedeemedByUserException() {
        // given
        Coupon available = freshCoupon();
        given(couponSpiPort.findByCode(any())).willReturn(Optional.of(available));
        given(geolocationSpiPort.resolveCountry(any())).willReturn(Country.of(COUNTRY));
        given(redemptionSpiPort.existsByCodeAndUserId(any(), any())).willReturn(true);

        // when / then
        assertThatThrownBy(() -> service.redeem(command()))
            .isInstanceOf(AlreadyRedeemedByUserException.class);

        then(couponSpiPort).should(never()).incrementUsesAtomically(any());
        then(redemptionSpiPort).should(never()).save(any());
    }

    @Test
    void givenValidRequestWhenRedeemThenIncrementsCounterAndSavesRedemption() {
        // given
        Coupon available = freshCoupon();
        given(couponSpiPort.findByCode(any())).willReturn(Optional.of(available));
        given(geolocationSpiPort.resolveCountry(any())).willReturn(Country.of(COUNTRY));
        given(redemptionSpiPort.existsByCodeAndUserId(any(), any())).willReturn(false);
        given(couponSpiPort.incrementUsesAtomically(any())).willReturn(true);
        given(redemptionSpiPort.save(any())).willAnswer(invocation -> invocation.getArgument(0));

        // when
        RedeemCouponResult result = service.redeem(command());

        // then
        assertThat(result.couponCode()).isEqualTo(CODE);
        assertThat(result.userId()).isEqualTo(USER);
        assertThat(result.redeemedAt()).isEqualTo(FIXED_INSTANT);
        then(couponSpiPort).should().incrementUsesAtomically(eq(CouponCode.of(CODE)));
        then(redemptionSpiPort).should().save(any(CouponRedemption.class));
    }

    @Test
    void givenGeolocationServiceFailsWhenRedeemThenPropagatesGeolocationUnavailableException() {
        // given
        Coupon available = freshCoupon();
        given(couponSpiPort.findByCode(any())).willReturn(Optional.of(available));
        given(geolocationSpiPort.resolveCountry(any()))
            .willThrow(new GeolocationUnavailableException(IP));

        // when / then
        assertThatThrownBy(() -> service.redeem(command()))
            .isInstanceOf(GeolocationUnavailableException.class);

        then(couponSpiPort).should(never()).incrementUsesAtomically(any());
        then(redemptionSpiPort).should(never()).save(any());
    }

    @Test
    void givenDuplicateRedemptionDuringSaveWhenRedeemThenThrowsAlreadyRedeemedByUserException() {
        // given
        Coupon available = freshCoupon();
        given(couponSpiPort.findByCode(any())).willReturn(Optional.of(available));
        given(geolocationSpiPort.resolveCountry(any())).willReturn(Country.of(COUNTRY));
        given(redemptionSpiPort.existsByCodeAndUserId(any(), any())).willReturn(false);
        given(couponSpiPort.incrementUsesAtomically(any())).willReturn(true);
        willThrow(new DuplicateRedemptionException("dup", new RuntimeException()))
            .given(redemptionSpiPort).save(any());

        // when / then
        assertThatThrownBy(() -> service.redeem(command()))
            .isInstanceOf(AlreadyRedeemedByUserException.class);
    }

    @Test
    void givenNullCommandWhenRedeemThenThrowsNullPointerException() {
        // when / then
        assertThatThrownBy(() -> service.redeem(null))
            .isInstanceOf(NullPointerException.class);
    }

    private RedeemCouponCommand command() {
        return new RedeemCouponCommand(CODE, USER, IP);
    }

    private Coupon freshCoupon() {
        return Coupon.create(CouponCode.of(CODE), Country.of(COUNTRY), MaxUses.of(10), FIXED_INSTANT);
    }

    private Coupon exhaustedCoupon() {
        return Coupon.rehydrate(
            CouponCode.of(CODE),
            Country.of(COUNTRY),
            MaxUses.of(10),
            CurrentUses.of(10),
            FIXED_INSTANT,
            0L);
    }
}
