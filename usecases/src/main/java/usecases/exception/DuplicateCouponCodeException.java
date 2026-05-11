package usecases.exception;

public final class DuplicateCouponCodeException extends CouponUseCaseException {

    private final String couponCode;

    public DuplicateCouponCodeException(String couponCode) {
        super("Coupon with code " + couponCode + " already exists");
        this.couponCode = couponCode;
    }

    public String couponCode() {
        return couponCode;
    }
}
