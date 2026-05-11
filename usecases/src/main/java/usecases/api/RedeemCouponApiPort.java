package usecases.api;

public interface RedeemCouponApiPort {

    RedeemCouponResult redeem(RedeemCouponCommand command);
}
