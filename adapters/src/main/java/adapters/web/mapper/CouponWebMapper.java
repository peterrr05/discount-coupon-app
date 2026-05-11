package adapters.web.mapper;

import adapters.web.dto.CreateCouponResponse;
import adapters.web.dto.RedeemCouponResponse;
import core.model.Coupon;
import org.springframework.stereotype.Component;
import usecases.api.RedeemCouponResult;

@Component
public class CouponWebMapper {

    public CreateCouponResponse toCreateResponse(Coupon coupon) {
        return new CreateCouponResponse(
            coupon.code().value(),
            coupon.createdAt(),
            coupon.maxUses().value(),
            coupon.currentUses().value(),
            coupon.country().isoCode());
    }

    public RedeemCouponResponse toRedeemResponse(RedeemCouponResult result) {
        return new RedeemCouponResponse(result.couponCode(), result.userId(), result.redeemedAt());
    }
}
