package adapters.web.exception;

import org.springframework.http.HttpStatus;

import java.net.URI;

public enum ErrorCode {

    VALIDATION_ERROR(HttpStatus.BAD_REQUEST,
        "Validation error",
        "https://discount-coupon.app/problems/validation-error"),
    DUPLICATE_COUPON_CODE(HttpStatus.CONFLICT,
        "Duplicate coupon code",
        "https://discount-coupon.app/problems/duplicate-coupon-code"),
    COUPON_NOT_FOUND(HttpStatus.NOT_FOUND,
        "Coupon not found",
        "https://discount-coupon.app/problems/coupon-not-found"),
    COUPON_EXHAUSTED(HttpStatus.CONFLICT,
        "Coupon exhausted",
        "https://discount-coupon.app/problems/coupon-exhausted"),
    COUNTRY_NOT_ALLOWED(HttpStatus.FORBIDDEN,
        "Country not allowed",
        "https://discount-coupon.app/problems/country-not-allowed"),
    ALREADY_REDEEMED_BY_USER(HttpStatus.CONFLICT,
        "Already redeemed",
        "https://discount-coupon.app/problems/already-redeemed-by-user"),
    GEOLOCATION_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE,
        "Geolocation service unavailable",
        "https://discount-coupon.app/problems/geolocation-unavailable"),
    RATE_LIMIT_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS,
        "Too many requests",
        "https://discount-coupon.app/problems/rate-limit-exceeded"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR,
        "Internal server error",
        "https://discount-coupon.app/problems/internal-error");

    private final HttpStatus status;
    private final String title;
    private final URI type;

    ErrorCode(HttpStatus status, String title, String type) {
        this.status = status;
        this.title = title;
        this.type = URI.create(type);
    }

    public HttpStatus status() {
        return status;
    }

    public String title() {
        return title;
    }

    public URI type() {
        return type;
    }
}
