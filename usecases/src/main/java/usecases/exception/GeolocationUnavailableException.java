package usecases.exception;

public final class GeolocationUnavailableException extends CouponUseCaseException {

    private final String ipAddress;

    public GeolocationUnavailableException(String ipAddress, Throwable cause) {
        super("Unable to resolve country for IP " + ipAddress, cause);
        this.ipAddress = ipAddress;
    }

    public GeolocationUnavailableException(String ipAddress) {
        super("Unable to resolve country for IP " + ipAddress);
        this.ipAddress = ipAddress;
    }

    public String ipAddress() {
        return ipAddress;
    }
}
