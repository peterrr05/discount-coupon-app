package usecases.service;

import core.model.Coupon;
import core.model.CouponCode;
import core.model.Country;
import core.model.MaxUses;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import usecases.api.CreateCouponCommand;
import usecases.exception.DuplicateCouponCodeException;
import usecases.spi.CouponSpiPort;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class CreateCouponServiceTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-05-11T10:15:30Z");

    @Mock
    private CouponSpiPort couponSpiPort;

    private CreateCouponService service;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(FIXED_INSTANT, ZoneOffset.UTC);
        service = new CreateCouponService(couponSpiPort, fixedClock);
    }

    @Test
    void givenNewCodeWhenCreateThenSavesAndReturnsCoupon() {
        // given
        CreateCouponCommand command = new CreateCouponCommand("WIOSNA", 100, "PL");
        given(couponSpiPort.findByCode(any())).willReturn(Optional.empty());
        given(couponSpiPort.save(any())).willAnswer(invocation -> invocation.getArgument(0));

        // when
        Coupon saved = service.create(command);

        // then
        assertThat(saved.code().value()).isEqualTo("WIOSNA");
        assertThat(saved.country().isoCode()).isEqualTo("PL");
        assertThat(saved.maxUses().value()).isEqualTo(100);
        assertThat(saved.currentUses().value()).isZero();
        assertThat(saved.createdAt()).isEqualTo(FIXED_INSTANT);
        then(couponSpiPort).should().save(any());
    }

    @Test
    void givenExistingCodeWhenCreateThenThrowsDuplicateCouponCodeException() {
        // given
        CreateCouponCommand command = new CreateCouponCommand("WIOSNA", 100, "PL");
        Coupon existing = Coupon.create(
            CouponCode.of("WIOSNA"), Country.of("PL"), MaxUses.of(50), FIXED_INSTANT);
        given(couponSpiPort.findByCode(any())).willReturn(Optional.of(existing));

        // when / then
        assertThatThrownBy(() -> service.create(command))
            .isInstanceOf(DuplicateCouponCodeException.class)
            .hasMessageContaining("WIOSNA");

        then(couponSpiPort).should(never()).save(any());
    }

    @Test
    void givenLowercaseCodeWhenCreateThenSavedCodeIsNormalized() {
        // given
        CreateCouponCommand command = new CreateCouponCommand("  wiosna  ", 10, "pl");
        given(couponSpiPort.findByCode(any())).willReturn(Optional.empty());
        given(couponSpiPort.save(any())).willAnswer(invocation -> invocation.getArgument(0));

        // when
        Coupon saved = service.create(command);

        // then
        ArgumentCaptor<Coupon> captor = ArgumentCaptor.forClass(Coupon.class);
        then(couponSpiPort).should().save(captor.capture());
        assertThat(captor.getValue().code().value()).isEqualTo("WIOSNA");
        assertThat(saved.country().isoCode()).isEqualTo("PL");
    }

    @Test
    void givenBlankCodeWhenCreateThenThrowsIllegalArgumentException() {
        // given
        CreateCouponCommand command = new CreateCouponCommand("   ", 10, "PL");

        // when / then
        assertThatThrownBy(() -> service.create(command))
            .isInstanceOf(IllegalArgumentException.class);

        then(couponSpiPort).should(never()).save(any());
    }

    @Test
    void givenNullCommandWhenCreateThenThrowsNullPointerException() {
        // when / then
        assertThatThrownBy(() -> service.create(null))
            .isInstanceOf(NullPointerException.class);
    }
}
