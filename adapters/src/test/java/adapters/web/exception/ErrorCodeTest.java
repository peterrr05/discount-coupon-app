package adapters.web.exception;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorCodeTest {

    private static final String PROBLEM_TYPE_PREFIX = "https://discount-coupon.app/problems/";

    @ParameterizedTest
    @EnumSource(ErrorCode.class)
    void givenAnyErrorCodeWhenAccessingPropertiesThenAllAreNonNull(ErrorCode errorCode) {
        // then
        assertThat(errorCode.status()).isNotNull();
        assertThat(errorCode.title()).isNotBlank();
        assertThat(errorCode.type()).isNotNull();
    }

    @ParameterizedTest
    @EnumSource(ErrorCode.class)
    void givenAnyErrorCodeWhenAccessingTypeThenUsesStableProblemNamespace(ErrorCode errorCode) {
        // then
        assertThat(errorCode.type().toString()).startsWith(PROBLEM_TYPE_PREFIX);
    }

    @Test
    void givenValidationErrorWhenAccessingStatusThenReturnsBadRequest() {
        // then
        assertThat(ErrorCode.VALIDATION_ERROR.status()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void givenDuplicateCouponCodeWhenAccessingStatusThenReturnsConflict() {
        // then
        assertThat(ErrorCode.DUPLICATE_COUPON_CODE.status()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void givenCouponNotFoundWhenAccessingStatusThenReturnsNotFound() {
        // then
        assertThat(ErrorCode.COUPON_NOT_FOUND.status()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void givenCouponExhaustedWhenAccessingStatusThenReturnsConflict() {
        // then
        assertThat(ErrorCode.COUPON_EXHAUSTED.status()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void givenCountryNotAllowedWhenAccessingStatusThenReturnsForbidden() {
        // then
        assertThat(ErrorCode.COUNTRY_NOT_ALLOWED.status()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void givenAlreadyRedeemedByUserWhenAccessingStatusThenReturnsConflict() {
        // then
        assertThat(ErrorCode.ALREADY_REDEEMED_BY_USER.status()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void givenGeolocationUnavailableWhenAccessingStatusThenReturnsServiceUnavailable() {
        // then
        assertThat(ErrorCode.GEOLOCATION_UNAVAILABLE.status()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void givenRateLimitExceededWhenAccessingStatusThenReturnsTooManyRequests() {
        // then
        assertThat(ErrorCode.RATE_LIMIT_EXCEEDED.status()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    void givenInternalErrorWhenAccessingStatusThenReturnsInternalServerError() {
        // then
        assertThat(ErrorCode.INTERNAL_ERROR.status()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
