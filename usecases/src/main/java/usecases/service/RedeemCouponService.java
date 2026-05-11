package usecases.service;

import core.model.Coupon;
import core.model.CouponCode;
import core.model.CouponRedemption;
import core.model.Country;
import core.model.IpAddress;
import core.model.UserId;
import usecases.api.RedeemCouponApiPort;
import usecases.api.RedeemCouponCommand;
import usecases.api.RedeemCouponResult;
import usecases.exception.AlreadyRedeemedByUserException;
import usecases.exception.CountryNotAllowedException;
import usecases.exception.CouponExhaustedException;
import usecases.exception.CouponNotFoundException;
import usecases.spi.CouponRedemptionSpiPort;
import usecases.spi.CouponSpiPort;
import usecases.spi.DuplicateRedemptionException;
import usecases.spi.GeolocationSpiPort;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

public class RedeemCouponService implements RedeemCouponApiPort {

    private final CouponSpiPort couponSpiPort;
    private final CouponRedemptionSpiPort redemptionSpiPort;
    private final GeolocationSpiPort geolocationSpiPort;
    private final Clock clock;

    public RedeemCouponService(CouponSpiPort couponSpiPort,
                               CouponRedemptionSpiPort redemptionSpiPort,
                               GeolocationSpiPort geolocationSpiPort,
                               Clock clock) {
        this.couponSpiPort = Objects.requireNonNull(couponSpiPort, "couponSpiPort");
        this.redemptionSpiPort = Objects.requireNonNull(redemptionSpiPort, "redemptionSpiPort");
        this.geolocationSpiPort = Objects.requireNonNull(geolocationSpiPort, "geolocationSpiPort");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public RedeemCouponResult redeem(RedeemCouponCommand command) {
        Objects.requireNonNull(command, "command");

        CouponCode code = CouponCode.of(command.rawCode());
        UserId userId = UserId.of(command.rawUserId());
        IpAddress ip = IpAddress.of(command.rawIp());

        Coupon coupon = loadCoupon(code);
        ensureNotExhausted(coupon);
        ensureCallerCountryMatches(coupon, ip);
        ensureNotAlreadyRedeemed(code, userId);

        consumeOneSlot(code);
        persistRedemption(code, userId);

        return new RedeemCouponResult(code.value(), userId.value(), currentInstant());
    }

    private Coupon loadCoupon(CouponCode code) {
        return couponSpiPort.findByCode(code)
            .orElseThrow(() -> new CouponNotFoundException(code.value()));
    }

    private void ensureNotExhausted(Coupon coupon) {
        if (coupon.isExhausted()) {
            throw new CouponExhaustedException(coupon.code().value());
        }
    }

    private void ensureCallerCountryMatches(Coupon coupon, IpAddress ip) {
        Country callerCountry = geolocationSpiPort.resolveCountry(ip);
        if (!coupon.isAllowedFor(callerCountry)) {
            throw new CountryNotAllowedException(
                coupon.code().value(),
                callerCountry.isoCode(),
                coupon.country().isoCode());
        }
    }

    private void ensureNotAlreadyRedeemed(CouponCode code, UserId userId) {
        if (redemptionSpiPort.existsByCodeAndUserId(code, userId)) {
            throw new AlreadyRedeemedByUserException(code.value(), userId.value());
        }
    }

    private void consumeOneSlot(CouponCode code) {
        boolean wasIncremented = couponSpiPort.incrementUsesAtomically(code);
        if (!wasIncremented) {
            throw new CouponExhaustedException(code.value());
        }
    }

    private void persistRedemption(CouponCode code, UserId userId) {
        try {
            redemptionSpiPort.save(CouponRedemption.record(code, userId, currentInstant()));
        } catch (DuplicateRedemptionException ex) {
            throw new AlreadyRedeemedByUserException(code.value(), userId.value());
        }
    }

    private Instant currentInstant() {
        return Instant.now(clock);
    }
}
