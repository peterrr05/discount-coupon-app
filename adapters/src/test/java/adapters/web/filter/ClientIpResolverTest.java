package adapters.web.filter;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class ClientIpResolverTest {

    private final ClientIpResolver resolver = new ClientIpResolver();

    @Test
    void givenNoForwardingHeadersWhenResolveThenReturnsRemoteAddr() {
        // given
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("192.0.2.1");

        // when
        String ip = resolver.resolve(request);

        // then
        assertThat(ip).isEqualTo("192.0.2.1");
    }

    @Test
    void givenXForwardedForWithMultipleHopsWhenResolveThenReturnsFirstHop() {
        // given
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "198.51.100.7, 198.51.100.99");
        request.setRemoteAddr("10.0.0.1");

        // when
        String ip = resolver.resolve(request);

        // then
        assertThat(ip).isEqualTo("198.51.100.7");
    }

    @Test
    void givenXRealIpHeaderWhenResolveThenReturnsItsValue() {
        // given
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Real-IP", "203.0.113.42");
        request.setRemoteAddr("10.0.0.1");

        // when
        String ip = resolver.resolve(request);

        // then
        assertThat(ip).isEqualTo("203.0.113.42");
    }

    @Test
    void givenBlankXForwardedForWhenResolveThenFallsBackToRemoteAddr() {
        // given
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Forwarded-For", "   ");
        request.setRemoteAddr("10.0.0.1");

        // when
        String ip = resolver.resolve(request);

        // then
        assertThat(ip).isEqualTo("10.0.0.1");
    }
}
