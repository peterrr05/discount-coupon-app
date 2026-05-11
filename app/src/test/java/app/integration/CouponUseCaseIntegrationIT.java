package app.integration;

import adapters.persistence.jpa.repository.CouponJpaRepository;
import adapters.persistence.jpa.repository.CouponRedemptionJpaRepository;
import app.App;
import core.model.Country;
import core.model.IpAddress;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import usecases.api.CreateCouponApiPort;
import usecases.api.CreateCouponCommand;
import usecases.api.RedeemCouponApiPort;
import usecases.api.RedeemCouponCommand;
import usecases.api.RedeemCouponResult;
import usecases.exception.AlreadyRedeemedByUserException;
import usecases.exception.CountryNotAllowedException;
import usecases.exception.CouponExhaustedException;
import usecases.exception.CouponNotFoundException;
import usecases.exception.DuplicateCouponCodeException;
import usecases.exception.GeolocationUnavailableException;
import usecases.spi.GeolocationSpiPort;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = {App.class, CouponUseCaseIntegrationIT.GeolocationStubConfig.class})
@ActiveProfiles("test")
class CouponUseCaseIntegrationIT {

    private static final String COUPON_CODE = "USECASE_CODE";
    private static final String COUPON_COUNTRY = "PL";
    private static final String FOREIGN_COUNTRY = "DE";
    private static final String CALLER_IP = "203.0.113.10";
    private static final int MAX_USES = 3;

    @Autowired
    private CreateCouponApiPort createCouponApiPort;

    @Autowired
    private RedeemCouponApiPort redeemCouponApiPort;

    @Autowired
    private CouponJpaRepository couponRepository;

    @Autowired
    private CouponRedemptionJpaRepository redemptionRepository;

    @Autowired
    private ProgrammableGeolocationStub geolocationStub;

    @TestConfiguration
    static class GeolocationStubConfig {
        @Bean
        @Primary
        ProgrammableGeolocationStub programmableGeolocationStub() {
            return new ProgrammableGeolocationStub();
        }
    }

    static class ProgrammableGeolocationStub implements GeolocationSpiPort {

        private final AtomicReference<String> nextCountry = new AtomicReference<>(COUPON_COUNTRY);
        private final AtomicReference<Boolean> failNext = new AtomicReference<>(false);

        @Override
        public Country resolveCountry(IpAddress ip) {
            if (Boolean.TRUE.equals(failNext.get())) {
                throw new GeolocationUnavailableException(ip.value());
            }
            return Country.of(nextCountry.get());
        }

        void returnCountry(String iso) {
            nextCountry.set(iso);
            failNext.set(false);
        }

        void simulateOutage() {
            failNext.set(true);
        }
    }

    @BeforeEach
    void cleanDatabase() {
        redemptionRepository.deleteAll();
        couponRepository.deleteAll();
        geolocationStub.returnCountry(COUPON_COUNTRY);
    }

    @Test
    void givenValidCommandWhenCreateThenCouponPersistedAtZeroUses() {
        // given
        CreateCouponCommand command = new CreateCouponCommand(COUPON_CODE, MAX_USES, COUPON_COUNTRY);

        // when
        createCouponApiPort.create(command);

        // then
        var persisted = couponRepository.findByCode(COUPON_CODE).orElseThrow();
        assertThat(persisted.getCode()).isEqualTo(COUPON_CODE);
        assertThat(persisted.getCountry()).isEqualTo(COUPON_COUNTRY);
        assertThat(persisted.getMaxUses()).isEqualTo(MAX_USES);
        assertThat(persisted.getCurrentUses()).isZero();
    }

    @Test
    void givenLowercaseCodeDuplicateWhenCreateTwiceThenSecondAttemptThrowsDuplicate() {
        // given
        createCouponApiPort.create(new CreateCouponCommand(COUPON_CODE, MAX_USES, COUPON_COUNTRY));

        // when / then
        assertThatThrownBy(() -> createCouponApiPort.create(
            new CreateCouponCommand(COUPON_CODE.toLowerCase(), MAX_USES, COUPON_COUNTRY)))
            .isInstanceOf(DuplicateCouponCodeException.class);
        assertThat(couponRepository.count()).isEqualTo(1);
    }

    @Test
    void givenMatchingCountryAndUnusedCouponWhenRedeemThenIncrementsUsesAndRecordsRedemption() {
        // given
        createCouponApiPort.create(new CreateCouponCommand(COUPON_CODE, MAX_USES, COUPON_COUNTRY));

        // when
        RedeemCouponResult result = redeemCouponApiPort.redeem(
            new RedeemCouponCommand(COUPON_CODE, "user-1", CALLER_IP));

        // then
        assertThat(result.couponCode()).isEqualTo(COUPON_CODE);
        assertThat(result.userId()).isEqualTo("user-1");
        assertThat(result.redeemedAt()).isNotNull();
        assertThat(couponRepository.findByCode(COUPON_CODE).orElseThrow().getCurrentUses()).isEqualTo(1);
        assertThat(redemptionRepository.countByCouponCode(COUPON_CODE)).isEqualTo(1);
    }

    @Test
    void givenMissingCouponWhenRedeemThenThrowsCouponNotFoundAndDoesNotPersistRedemption() {
        // when / then
        assertThatThrownBy(() -> redeemCouponApiPort.redeem(
            new RedeemCouponCommand("UNKNOWN", "user-1", CALLER_IP)))
            .isInstanceOf(CouponNotFoundException.class);

        assertThat(redemptionRepository.count()).isZero();
    }

    @Test
    void givenForeignCallerCountryWhenRedeemThenThrowsCountryNotAllowedAndKeepsUsesAtZero() {
        // given
        createCouponApiPort.create(new CreateCouponCommand(COUPON_CODE, MAX_USES, COUPON_COUNTRY));
        geolocationStub.returnCountry(FOREIGN_COUNTRY);

        // when / then
        assertThatThrownBy(() -> redeemCouponApiPort.redeem(
            new RedeemCouponCommand(COUPON_CODE, "user-1", CALLER_IP)))
            .isInstanceOf(CountryNotAllowedException.class);

        assertThat(couponRepository.findByCode(COUPON_CODE).orElseThrow().getCurrentUses()).isZero();
        assertThat(redemptionRepository.countByCouponCode(COUPON_CODE)).isZero();
    }

    @Test
    void givenSameUserRedeemsTwiceWhenRedeemThenThrowsAlreadyRedeemedOnceAndKeepsSingleRedemption() {
        // given
        createCouponApiPort.create(new CreateCouponCommand(COUPON_CODE, MAX_USES, COUPON_COUNTRY));
        redeemCouponApiPort.redeem(new RedeemCouponCommand(COUPON_CODE, "user-1", CALLER_IP));

        // when / then
        assertThatThrownBy(() -> redeemCouponApiPort.redeem(
            new RedeemCouponCommand(COUPON_CODE, "user-1", CALLER_IP)))
            .isInstanceOf(AlreadyRedeemedByUserException.class);

        assertThat(redemptionRepository.countByCouponCode(COUPON_CODE)).isEqualTo(1);
        assertThat(couponRepository.findByCode(COUPON_CODE).orElseThrow().getCurrentUses()).isEqualTo(1);
    }

    @Test
    void givenExhaustedCouponWhenAdditionalRedeemThenThrowsCouponExhaustedAndCounterStaysAtMax() {
        // given
        createCouponApiPort.create(new CreateCouponCommand(COUPON_CODE, MAX_USES, COUPON_COUNTRY));
        for (int userIndex = 0; userIndex < MAX_USES; userIndex++) {
            redeemCouponApiPort.redeem(new RedeemCouponCommand(COUPON_CODE, "user-" + userIndex, CALLER_IP));
        }

        // when / then
        assertThatThrownBy(() -> redeemCouponApiPort.redeem(
            new RedeemCouponCommand(COUPON_CODE, "user-overflow", CALLER_IP)))
            .isInstanceOf(CouponExhaustedException.class);

        assertThat(couponRepository.findByCode(COUPON_CODE).orElseThrow().getCurrentUses()).isEqualTo(MAX_USES);
        assertThat(redemptionRepository.countByCouponCode(COUPON_CODE)).isEqualTo(MAX_USES);
    }

    @Test
    void givenGeolocationOutageWhenRedeemThenThrowsGeolocationUnavailableAndKeepsCouponIntact() {
        // given
        createCouponApiPort.create(new CreateCouponCommand(COUPON_CODE, MAX_USES, COUPON_COUNTRY));
        geolocationStub.simulateOutage();

        // when / then
        assertThatThrownBy(() -> redeemCouponApiPort.redeem(
            new RedeemCouponCommand(COUPON_CODE, "user-1", CALLER_IP)))
            .isInstanceOf(GeolocationUnavailableException.class);

        assertThat(couponRepository.findByCode(COUPON_CODE).orElseThrow().getCurrentUses()).isZero();
    }

    @Test
    void givenRedeemViaLowercaseCodeWhenRedeemThenNormalizesAndRedeemsOriginalCoupon() {
        // given
        createCouponApiPort.create(new CreateCouponCommand(COUPON_CODE, MAX_USES, COUPON_COUNTRY));

        // when
        redeemCouponApiPort.redeem(new RedeemCouponCommand(COUPON_CODE.toLowerCase(), "user-mixed", CALLER_IP));

        // then
        assertThat(couponRepository.findByCode(COUPON_CODE).orElseThrow().getCurrentUses()).isEqualTo(1);
        assertThat(redemptionRepository.countByCouponCode(COUPON_CODE)).isEqualTo(1);
    }
}
