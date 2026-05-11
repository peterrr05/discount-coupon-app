package usecases.exception;

public final class CouponExhaustedException extends CouponUseCaseException {

    private final String couponCode;

    public CouponExhaustedException(String couponCode) {
        super("Coupon " + couponCode + " has reached its maximum number of redemptions");
        this.couponCode = couponCode;
    }

    public String couponCode() {
        return couponCode;
    }
}
