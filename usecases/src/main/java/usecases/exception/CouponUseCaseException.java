package usecases.exception;

public abstract sealed class CouponUseCaseException extends RuntimeException
    permits DuplicateCouponCodeException,
            CouponNotFoundException,
            CouponExhaustedException,
            CountryNotAllowedException,
            AlreadyRedeemedByUserException,
            GeolocationUnavailableException {

    protected CouponUseCaseException(String message) {
        super(message);
    }

    protected CouponUseCaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
