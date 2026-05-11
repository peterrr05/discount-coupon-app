package adapters.web.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.core.MethodParameter;
import usecases.exception.AlreadyRedeemedByUserException;
import usecases.exception.CountryNotAllowedException;
import usecases.exception.CouponExhaustedException;
import usecases.exception.CouponNotFoundException;
import usecases.exception.DuplicateCouponCodeException;
import usecases.exception.GeolocationUnavailableException;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler(new ProblemDetailFactory());
        request = newRequest("/api/v1/coupons");
    }

    @Test
    void givenDuplicateExceptionWhenHandleThenReturnsConflictProblem() {
        // when
        ResponseEntity<ProblemDetail> response = handler.handleDuplicate(
            new DuplicateCouponCodeException("WIOSNA"), request);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getProperties()).containsEntry("errorCode", "DUPLICATE_COUPON_CODE");
        assertThat(response.getBody().getProperties()).containsEntry("couponCode", "WIOSNA");
    }

    @Test
    void givenNotFoundExceptionWhenHandleThenReturnsNotFoundProblem() {
        ResponseEntity<ProblemDetail> response = handler.handleNotFound(
            new CouponNotFoundException("ABSENT"), request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody().getProperties()).containsEntry("errorCode", "COUPON_NOT_FOUND");
    }

    @Test
    void givenExhaustedExceptionWhenHandleThenReturnsConflictProblem() {
        ResponseEntity<ProblemDetail> response = handler.handleExhausted(
            new CouponExhaustedException("WIOSNA"), request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getProperties()).containsEntry("errorCode", "COUPON_EXHAUSTED");
    }

    @Test
    void givenCountryExceptionWhenHandleThenReturnsForbiddenProblem() {
        ResponseEntity<ProblemDetail> response = handler.handleCountry(
            new CountryNotAllowedException("WIOSNA", "DE", "PL"), request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().getProperties()).containsEntry("errorCode", "COUNTRY_NOT_ALLOWED");
        assertThat(response.getBody().getProperties()).containsEntry("requiredCountry", "PL");
    }

    @Test
    void givenAlreadyRedeemedExceptionWhenHandleThenReturnsConflictProblem() {
        ResponseEntity<ProblemDetail> response = handler.handleAlreadyRedeemed(
            new AlreadyRedeemedByUserException("WIOSNA", "user-42"), request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getProperties()).containsEntry("errorCode", "ALREADY_REDEEMED_BY_USER");
    }

    @Test
    void givenGeolocationExceptionWhenHandleThenReturnsServiceUnavailable() {
        ResponseEntity<ProblemDetail> response = handler.handleGeolocation(
            new GeolocationUnavailableException("203.0.113.10"), request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(response.getBody().getProperties()).containsEntry("errorCode", "GEOLOCATION_UNAVAILABLE");
    }

    @Test
    void givenMalformedBodyWhenHandleThenReturnsBadRequest() {
        HttpMessageNotReadableException ex =
            new HttpMessageNotReadableException("bad", new org.springframework.mock.http.MockHttpInputMessage(new byte[0]));
        ResponseEntity<ProblemDetail> response = handler.handleMalformedBody(ex, request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getProperties()).containsEntry("errorCode", "VALIDATION_ERROR");
    }

    @Test
    void givenIllegalArgumentWhenHandleThenReturnsBadRequest() {
        ResponseEntity<ProblemDetail> response = handler.handleIllegalArgument(
            new IllegalArgumentException("bad value"), request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getProperties()).containsEntry("errorCode", "VALIDATION_ERROR");
    }

    @Test
    void givenUnknownExceptionWhenHandleThenReturnsInternalError() {
        ResponseEntity<ProblemDetail> response = handler.handleUnknown(new RuntimeException("boom"), request);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().getProperties()).containsEntry("errorCode", "INTERNAL_ERROR");
    }

    @Test
    void givenValidationExceptionWhenHandleThenReturnsViolationsList() throws Exception {
        // given
        Method method = SampleTarget.class.getDeclaredMethod("noop", String.class);
        MethodParameter parameter = new MethodParameter(method, 0);
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new SampleTarget(), "target");
        bindingResult.addError(new FieldError("target", "code", "must not be blank"));
        MethodArgumentNotValidException ex = new MethodArgumentNotValidException(parameter, bindingResult);

        // when
        ResponseEntity<ProblemDetail> response = handler.handleValidation(ex, request);

        // then
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getProperties()).containsKey("violations");
    }

    private HttpServletRequest newRequest(String uri) {
        MockHttpServletRequest mock = new MockHttpServletRequest();
        mock.setRequestURI(uri);
        return mock;
    }

    static final class SampleTarget {
        String code;

        @SuppressWarnings("unused")
        void noop(String code) {
        }
    }
}
