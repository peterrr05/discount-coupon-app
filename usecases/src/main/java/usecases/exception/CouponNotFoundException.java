package usecases.exception;

public final class CouponNotFoundException extends CouponUseCaseException {

    private final String couponCode;

    public CouponNotFoundException(String couponCode) {
        super("Coupon with code " + couponCode + " does not exist");
        this.couponCode = couponCode;
    }

    public String couponCode() {
        return couponCode;
    }
}
