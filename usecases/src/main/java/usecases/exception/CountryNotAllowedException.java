package usecases.exception;

public final class CountryNotAllowedException extends CouponUseCaseException {

    private final String couponCode;
    private final String callerCountry;
    private final String requiredCountry;

    public CountryNotAllowedException(String couponCode, String callerCountry, String requiredCountry) {
        super("Coupon " + couponCode + " is restricted to " + requiredCountry
            + " but caller is in " + callerCountry);
        this.couponCode = couponCode;
        this.callerCountry = callerCountry;
        this.requiredCountry = requiredCountry;
    }

    public String couponCode() {
        return couponCode;
    }

    public String callerCountry() {
        return callerCountry;
    }

    public String requiredCountry() {
        return requiredCountry;
    }
}
