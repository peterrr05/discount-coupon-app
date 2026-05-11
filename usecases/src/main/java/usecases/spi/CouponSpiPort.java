package usecases.spi;

import core.model.Coupon;
import core.model.CouponCode;

import java.util.Optional;

public interface CouponSpiPort {

    Optional<Coupon> findByCode(CouponCode code);

    Coupon save(Coupon coupon);

    boolean incrementUsesAtomically(CouponCode code);
}
