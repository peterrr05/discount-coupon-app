package adapters.web.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import usecases.exception.AlreadyRedeemedByUserException;
import usecases.exception.CountryNotAllowedException;
import usecases.exception.CouponExhaustedException;
import usecases.exception.CouponNotFoundException;
import usecases.exception.DuplicateCouponCodeException;
import usecases.exception.GeolocationUnavailableException;

import java.util.List;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ProblemDetailFactory problemDetailFactory;

    public GlobalExceptionHandler(ProblemDetailFactory problemDetailFactory) {
        this.problemDetailFactory = problemDetailFactory;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex,
                                                          HttpServletRequest request) {
        List<String> violations = ex.getBindingResult().getFieldErrors().stream()
            .map(error -> error.getField() + ": " + error.getDefaultMessage())
            .collect(Collectors.toList());

        ProblemDetail problem = problemDetailFactory.problem(
            ErrorCode.VALIDATION_ERROR,
            "Request body is invalid.",
            request);
        problem.setProperty("violations", violations);

        return statusResponse(ErrorCode.VALIDATION_ERROR.status(), problem);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleMalformedBody(HttpMessageNotReadableException ex,
                                                             HttpServletRequest request) {
        ProblemDetail problem = problemDetailFactory.problem(
            ErrorCode.VALIDATION_ERROR,
            "Request body cannot be parsed.",
            request);
        return statusResponse(ErrorCode.VALIDATION_ERROR.status(), problem);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgument(IllegalArgumentException ex,
                                                               HttpServletRequest request) {
        ProblemDetail problem = problemDetailFactory.problem(
            ErrorCode.VALIDATION_ERROR,
            ex.getMessage(),
            request);
        return statusResponse(ErrorCode.VALIDATION_ERROR.status(), problem);
    }

    @ExceptionHandler(DuplicateCouponCodeException.class)
    public ResponseEntity<ProblemDetail> handleDuplicate(DuplicateCouponCodeException ex,
                                                         HttpServletRequest request) {
        ProblemDetail problem = problemDetailFactory.problem(
            ErrorCode.DUPLICATE_COUPON_CODE,
            "Coupon " + ex.couponCode() + " already exists.",
            request);
        problem.setProperty("couponCode", ex.couponCode());
        return statusResponse(ErrorCode.DUPLICATE_COUPON_CODE.status(), problem);
    }

    @ExceptionHandler(CouponNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(CouponNotFoundException ex,
                                                        HttpServletRequest request) {
        ProblemDetail problem = problemDetailFactory.problem(
            ErrorCode.COUPON_NOT_FOUND,
            "Coupon " + ex.couponCode() + " does not exist.",
            request);
        problem.setProperty("couponCode", ex.couponCode());
        return statusResponse(ErrorCode.COUPON_NOT_FOUND.status(), problem);
    }

    @ExceptionHandler(CouponExhaustedException.class)
    public ResponseEntity<ProblemDetail> handleExhausted(CouponExhaustedException ex,
                                                         HttpServletRequest request) {
        ProblemDetail problem = problemDetailFactory.problem(
            ErrorCode.COUPON_EXHAUSTED,
            "Coupon " + ex.couponCode() + " has reached its maximum number of redemptions.",
            request);
        problem.setProperty("couponCode", ex.couponCode());
        return statusResponse(ErrorCode.COUPON_EXHAUSTED.status(), problem);
    }

    @ExceptionHandler(CountryNotAllowedException.class)
    public ResponseEntity<ProblemDetail> handleCountry(CountryNotAllowedException ex,
                                                       HttpServletRequest request) {
        ProblemDetail problem = problemDetailFactory.problem(
            ErrorCode.COUNTRY_NOT_ALLOWED,
            "Coupon " + ex.couponCode()
                + " can only be redeemed from " + ex.requiredCountry() + ".",
            request);
        problem.setProperty("couponCode", ex.couponCode());
        problem.setProperty("requiredCountry", ex.requiredCountry());
        problem.setProperty("callerCountry", ex.callerCountry());
        return statusResponse(ErrorCode.COUNTRY_NOT_ALLOWED.status(), problem);
    }

    @ExceptionHandler(AlreadyRedeemedByUserException.class)
    public ResponseEntity<ProblemDetail> handleAlreadyRedeemed(AlreadyRedeemedByUserException ex,
                                                               HttpServletRequest request) {
        ProblemDetail problem = problemDetailFactory.problem(
            ErrorCode.ALREADY_REDEEMED_BY_USER,
            "User " + ex.userId() + " has already redeemed coupon " + ex.couponCode() + ".",
            request);
        problem.setProperty("couponCode", ex.couponCode());
        problem.setProperty("userId", ex.userId());
        return statusResponse(ErrorCode.ALREADY_REDEEMED_BY_USER.status(), problem);
    }

    @ExceptionHandler(GeolocationUnavailableException.class)
    public ResponseEntity<ProblemDetail> handleGeolocation(GeolocationUnavailableException ex,
                                                           HttpServletRequest request) {
        log.warn("Geolocation lookup failed for ip {}", ex.ipAddress(), ex);
        ProblemDetail problem = problemDetailFactory.problem(
            ErrorCode.GEOLOCATION_UNAVAILABLE,
            "Unable to resolve country for the caller IP.",
            request);
        return statusResponse(ErrorCode.GEOLOCATION_UNAVAILABLE.status(), problem);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnknown(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception", ex);
        ProblemDetail problem = problemDetailFactory.problem(
            ErrorCode.INTERNAL_ERROR,
            "An unexpected error occurred.",
            request);
        return statusResponse(ErrorCode.INTERNAL_ERROR.status(), problem);
    }

    private ResponseEntity<ProblemDetail> statusResponse(HttpStatus status, ProblemDetail problem) {
        return ResponseEntity.status(status).body(problem);
    }
}
