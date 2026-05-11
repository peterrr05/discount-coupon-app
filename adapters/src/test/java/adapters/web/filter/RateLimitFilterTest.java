package adapters.web.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class RateLimitFilterTest {

    private static final long ALLOWED_PER_MINUTE = 3;
    private static final String CALLER_IP = "203.0.113.10";

    private RateLimitFilter filter;

    @BeforeEach
    void setUp() {
        filter = new RateLimitFilter(new ClientIpResolver(), new ObjectMapper(), ALLOWED_PER_MINUTE);
    }

    @Test
    void givenRequestsWithinLimitWhenFilterThenAllForwarded() throws Exception {
        for (int i = 0; i < ALLOWED_PER_MINUTE; i++) {
            // given
            MockHttpServletResponse response = newResponse();

            // when
            filter.doFilter(newRequest(), response, new MockFilterChain());

            // then
            assertThat(response.getStatus()).isEqualTo(200);
        }
    }

    @Test
    void givenRequestsOverLimitWhenFilterThenLastIsRejectedWithProblemDetail() throws Exception {
        for (int i = 0; i < ALLOWED_PER_MINUTE; i++) {
            filter.doFilter(newRequest(), newResponse(), new MockFilterChain());
        }

        // when
        MockHttpServletResponse response = newResponse();
        filter.doFilter(newRequest(), response, new MockFilterChain());

        // then
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isNotNull();
        assertThat(response.getContentAsString()).contains("RATE_LIMIT_EXCEEDED");
    }

    @Test
    void givenActuatorPathWhenFilterThenSkipsRateLimiting() throws Exception {
        for (int i = 0; i < ALLOWED_PER_MINUTE + 5; i++) {
            // given
            MockHttpServletRequest request = newRequest();
            request.setRequestURI("/actuator/health");
            MockHttpServletResponse response = newResponse();

            // when
            filter.doFilter(request, response, new MockFilterChain());

            // then
            assertThat(response.getStatus()).isEqualTo(200);
        }
    }

    private MockHttpServletRequest newRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/v1/coupons");
        request.setRemoteAddr(CALLER_IP);
        return request;
    }

    private MockHttpServletResponse newResponse() {
        return new MockHttpServletResponse();
    }
}
