package usecases.spi;

import core.model.CouponCode;
import core.model.CouponRedemption;
import core.model.UserId;

public interface CouponRedemptionSpiPort {

    boolean existsByCodeAndUserId(CouponCode code, UserId userId);

    CouponRedemption save(CouponRedemption redemption);
}
