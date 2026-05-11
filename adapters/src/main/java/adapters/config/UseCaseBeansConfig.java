package adapters.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import usecases.api.CreateCouponApiPort;
import usecases.api.RedeemCouponApiPort;
import usecases.service.CreateCouponService;
import usecases.service.RedeemCouponService;
import usecases.spi.CouponRedemptionSpiPort;
import usecases.spi.CouponSpiPort;
import usecases.spi.GeolocationSpiPort;

import java.time.Clock;

@Configuration
public class UseCaseBeansConfig {

    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }

    @Bean
    public CreateCouponApiPort createCouponApiPort(CouponSpiPort couponSpiPort, Clock clock) {
        return new CreateCouponService(couponSpiPort, clock);
    }

    @Bean
    public RedeemCouponApiPort redeemCouponApiPort(CouponSpiPort couponSpiPort,
                                                   CouponRedemptionSpiPort redemptionSpiPort,
                                                   GeolocationSpiPort geolocationSpiPort,
                                                   Clock clock) {
        return new RedeemCouponService(couponSpiPort, redemptionSpiPort, geolocationSpiPort, clock);
    }
}
