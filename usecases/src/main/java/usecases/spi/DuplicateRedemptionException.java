package usecases.spi;

public class DuplicateRedemptionException extends RuntimeException {

    public DuplicateRedemptionException(String message, Throwable cause) {
        super(message, cause);
    }
}
