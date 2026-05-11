package usecases.exception;

public final class AlreadyRedeemedByUserException extends CouponUseCaseException {

    private final String couponCode;
    private final String userId;

    public AlreadyRedeemedByUserException(String couponCode, String userId) {
        super("User " + userId + " has already redeemed coupon " + couponCode);
        this.couponCode = couponCode;
        this.userId = userId;
    }

    public String couponCode() {
        return couponCode;
    }

    public String userId() {
        return userId;
    }
}
