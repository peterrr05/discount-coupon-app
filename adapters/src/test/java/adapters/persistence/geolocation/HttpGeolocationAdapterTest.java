package adapters.persistence.geolocation;

import core.model.Country;
import core.model.IpAddress;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import usecases.exception.GeolocationUnavailableException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HttpGeolocationAdapterTest {

    private static final String IP = "203.0.113.10";
    private static final String BASE_URL = "http://ip-api.com";

    private MockRestServiceServer mockServer;
    private HttpGeolocationAdapter adapter;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        mockServer = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.build();
        adapter = new HttpGeolocationAdapter(restClient, "");
    }

    @Test
    void givenSuccessfulApiResponseWhenResolveCountryThenReturnsCountry() {
        // given
        mockServer.expect(requestTo(BASE_URL + "/json/" + IP + "?fields=status,countryCode,message"))
            .andExpect(method(org.springframework.http.HttpMethod.GET))
            .andRespond(withSuccess(
                "{\"status\":\"success\",\"countryCode\":\"PL\"}",
                MediaType.APPLICATION_JSON));

        // when
        Country country = adapter.resolveCountry(IpAddress.of(IP));

        // then
        assertThat(country.isoCode()).isEqualTo("PL");
        mockServer.verify();
    }

    @Test
    void givenFailStatusFromApiWhenResolveCountryThenThrowsGeolocationUnavailable() {
        // given
        mockServer.expect(requestTo(BASE_URL + "/json/" + IP + "?fields=status,countryCode,message"))
            .andRespond(withSuccess(
                "{\"status\":\"fail\",\"message\":\"reserved range\"}",
                MediaType.APPLICATION_JSON));

        // when / then
        assertThatThrownBy(() -> adapter.resolveCountry(IpAddress.of(IP)))
            .isInstanceOf(GeolocationUnavailableException.class);
    }

    @Test
    void givenHttpErrorFromApiWhenResolveCountryThenThrowsGeolocationUnavailable() {
        // given
        mockServer.expect(requestTo(BASE_URL + "/json/" + IP + "?fields=status,countryCode,message"))
            .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        // when / then
        assertThatThrownBy(() -> adapter.resolveCountry(IpAddress.of(IP)))
            .isInstanceOf(GeolocationUnavailableException.class);
    }

    @Test
    void givenSuccessButBlankCountryWhenResolveCountryThenThrowsGeolocationUnavailable() {
        // given
        mockServer.expect(requestTo(BASE_URL + "/json/" + IP + "?fields=status,countryCode,message"))
            .andRespond(withSuccess(
                "{\"status\":\"success\",\"countryCode\":\"\"}",
                MediaType.APPLICATION_JSON));

        // when / then
        assertThatThrownBy(() -> adapter.resolveCountry(IpAddress.of(IP)))
            .isInstanceOf(GeolocationUnavailableException.class);
    }

    @Test
    void givenPrivateIpAndConfiguredFallbackWhenResolveCountryThenReturnsFallbackWithoutRemoteCall() {
        // given
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer strictServer = MockRestServiceServer.bindTo(builder).build();
        HttpGeolocationAdapter fallbackAdapter = new HttpGeolocationAdapter(builder.build(), "PL");

        // when
        Country country = fallbackAdapter.resolveCountry(IpAddress.of("172.26.0.1"));

        // then
        assertThat(country.isoCode()).isEqualTo("PL");
        strictServer.verify();
    }

    @Test
    void givenPrivateIpAndNoFallbackWhenResolveCountryThenDelegatesToRemote() {
        // given
        mockServer.expect(requestTo(BASE_URL + "/json/10.0.0.1?fields=status,countryCode,message"))
            .andRespond(withSuccess(
                "{\"status\":\"fail\",\"message\":\"reserved range\"}",
                MediaType.APPLICATION_JSON));

        // when / then
        assertThatThrownBy(() -> adapter.resolveCountry(IpAddress.of("10.0.0.1")))
            .isInstanceOf(GeolocationUnavailableException.class);
    }
}
