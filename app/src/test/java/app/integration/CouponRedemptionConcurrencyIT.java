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
import usecases.exception.AlreadyRedeemedByUserException;
import usecases.exception.CouponExhaustedException;
import usecases.spi.GeolocationSpiPort;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = {App.class, CouponRedemptionConcurrencyIT.StubGeolocationConfig.class})
@ActiveProfiles("test")
class CouponRedemptionConcurrencyIT {

    private static final String CODE = "BLACKFRIDAY";
    private static final int MAX_USES = 10;
    private static final int CONCURRENT_REQUESTS = 50;

    @Autowired
    private CreateCouponApiPort createCouponApiPort;

    @Autowired
    private RedeemCouponApiPort redeemCouponApiPort;

    @Autowired
    private CouponJpaRepository couponRepository;

    @Autowired
    private CouponRedemptionJpaRepository redemptionRepository;

    @TestConfiguration
    static class StubGeolocationConfig {
        @Bean
        @Primary
        GeolocationSpiPort stubGeolocation() {
            return new StubGeolocationAdapter();
        }
    }

    static class StubGeolocationAdapter implements GeolocationSpiPort {
        @Override
        public Country resolveCountry(IpAddress ip) {
            return Country.of("PL");
        }
    }

    @BeforeEach
    void cleanup() {
        redemptionRepository.deleteAll();
        couponRepository.deleteAll();
    }

    @Test
    void givenCouponWithMaxUsesTenWhenFiftyParallelRedemptionsThenExactlyTenSucceed() throws Exception {
        // given
        createCouponApiPort.create(new CreateCouponCommand(CODE, MAX_USES, "PL"));
        ExecutorService executor = Executors.newFixedThreadPool(16);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger exhaustedFailures = new AtomicInteger();
        AtomicInteger otherFailures = new AtomicInteger();

        try {
            List<Future<Void>> futures = new ArrayList<>();
            for (int userIndex = 0; userIndex < CONCURRENT_REQUESTS; userIndex++) {
                final String userId = "user-" + userIndex;
                futures.add(executor.submit(() -> {
                    try {
                        redeemCouponApiPort.redeem(new RedeemCouponCommand(CODE, userId, "203.0.113.10"));
                        successes.incrementAndGet();
                    } catch (CouponExhaustedException ex) {
                        exhaustedFailures.incrementAndGet();
                    } catch (AlreadyRedeemedByUserException ex) {
                        otherFailures.incrementAndGet();
                    } catch (RuntimeException ex) {
                        otherFailures.incrementAndGet();
                    }
                    return null;
                }));
            }
            for (Future<Void> future : futures) {
                future.get(30, TimeUnit.SECONDS);
            }
        } finally {
            executor.shutdownNow();
        }

        // then
        assertThat(successes).hasValue(MAX_USES);
        assertThat(redemptionRepository.countByCouponCode(CODE)).isEqualTo(MAX_USES);
        assertThat(couponRepository.findByCode(CODE).orElseThrow().getCurrentUses()).isEqualTo(MAX_USES);
        assertThat(otherFailures).hasValueLessThanOrEqualTo(0);
        assertThat(exhaustedFailures.get() + successes.get()).isEqualTo(CONCURRENT_REQUESTS);
    }
}
