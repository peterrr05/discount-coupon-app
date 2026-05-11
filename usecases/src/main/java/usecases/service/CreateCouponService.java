package usecases.service;

import core.model.Coupon;
import core.model.CouponCode;
import core.model.Country;
import core.model.MaxUses;
import usecases.api.CreateCouponApiPort;
import usecases.api.CreateCouponCommand;
import usecases.exception.DuplicateCouponCodeException;
import usecases.spi.CouponSpiPort;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

public class CreateCouponService implements CreateCouponApiPort {

    private final CouponSpiPort couponSpiPort;
    private final Clock clock;

    public CreateCouponService(CouponSpiPort couponSpiPort, Clock clock) {
        this.couponSpiPort = Objects.requireNonNull(couponSpiPort, "couponSpiPort");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Coupon create(CreateCouponCommand command) {
        Objects.requireNonNull(command, "command");

        CouponCode code = CouponCode.of(command.rawCode());
        Country country = Country.of(command.rawCountry());
        MaxUses maxUses = MaxUses.of(command.maxUses());

        ensureCodeNotTaken(code);

        Coupon coupon = Coupon.create(code, country, maxUses, currentInstant());

        return couponSpiPort.save(coupon);
    }

    private void ensureCodeNotTaken(CouponCode code) {
        if (couponSpiPort.findByCode(code).isPresent()) {
            throw new DuplicateCouponCodeException(code.value());
        }
    }

    private Instant currentInstant() {
        return Instant.now(clock);
    }
}
