package usecases.api;

import core.model.Coupon;

public interface CreateCouponApiPort {

    Coupon create(CreateCouponCommand command);
}
