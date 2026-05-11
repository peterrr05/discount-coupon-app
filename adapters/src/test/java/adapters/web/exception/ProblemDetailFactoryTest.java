package adapters.web.exception;

import adapters.web.filter.CorrelationIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

class ProblemDetailFactoryTest {

    private static final String REQUEST_URI = "/api/v1/coupons";
    private static final String SAMPLE_DETAIL = "Coupon WIOSNA already exists";
    private static final String SAMPLE_CORRELATION_ID = "00000000-0000-0000-0000-000000000001";

    private final ProblemDetailFactory factory = new ProblemDetailFactory();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void givenErrorCodeAndRequestWhenProblemThenPopulatesStandardFields() {
        // given
        HttpServletRequest request = requestFor(REQUEST_URI);

        // when
        ProblemDetail problem = factory.problem(ErrorCode.DUPLICATE_COUPON_CODE, SAMPLE_DETAIL, request);

        // then
        assertThat(problem.getStatus()).isEqualTo(ErrorCode.DUPLICATE_COUPON_CODE.status().value());
        assertThat(problem.getTitle()).isEqualTo(ErrorCode.DUPLICATE_COUPON_CODE.title());
        assertThat(problem.getType()).isEqualTo(ErrorCode.DUPLICATE_COUPON_CODE.type());
        assertThat(problem.getDetail()).isEqualTo(SAMPLE_DETAIL);
        assertThat(problem.getInstance()).isEqualTo(URI.create(REQUEST_URI));
    }

    @Test
    void givenErrorCodeAndRequestWhenProblemThenSetsErrorCodeProperty() {
        // given
        HttpServletRequest request = requestFor(REQUEST_URI);

        // when
        ProblemDetail problem = factory.problem(ErrorCode.COUPON_NOT_FOUND, SAMPLE_DETAIL, request);

        // then
        assertThat(problem.getProperties())
            .containsEntry("errorCode", ErrorCode.COUPON_NOT_FOUND.name());
    }

    @Test
    void givenCorrelationIdInMdcWhenProblemThenAttachesCorrelationIdProperty() {
        // given
        MDC.put(CorrelationIdFilter.MDC_KEY, SAMPLE_CORRELATION_ID);
        HttpServletRequest request = requestFor(REQUEST_URI);

        // when
        ProblemDetail problem = factory.problem(ErrorCode.INTERNAL_ERROR, SAMPLE_DETAIL, request);

        // then
        assertThat(problem.getProperties())
            .containsEntry("correlationId", SAMPLE_CORRELATION_ID);
    }

    @Test
    void givenNoCorrelationIdInMdcWhenProblemThenOmitsCorrelationIdProperty() {
        // given
        HttpServletRequest request = requestFor(REQUEST_URI);

        // when
        ProblemDetail problem = factory.problem(ErrorCode.VALIDATION_ERROR, SAMPLE_DETAIL, request);

        // then
        assertThat(problem.getProperties())
            .doesNotContainKey("correlationId");
    }

    @Test
    void givenDifferentRequestUriWhenProblemThenInstanceMatchesRequest() {
        // given
        String otherUri = "/api/v1/coupons/WIOSNA/redemptions";
        HttpServletRequest request = requestFor(otherUri);

        // when
        ProblemDetail problem = factory.problem(ErrorCode.RATE_LIMIT_EXCEEDED, SAMPLE_DETAIL, request);

        // then
        assertThat(problem.getInstance()).isEqualTo(URI.create(otherUri));
    }

    private HttpServletRequest requestFor(String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(uri);
        return request;
    }
}
