package adapters.persistence.geolocation;

import core.model.Country;
import core.model.IpAddress;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import usecases.exception.GeolocationUnavailableException;
import usecases.spi.GeolocationSpiPort;

import java.util.Objects;
import java.util.Optional;

@Component
public class HttpGeolocationAdapter implements GeolocationSpiPort {

    static final String CACHE_NAME = "ip-country";
    private static final String OK_STATUS = "success";

    private final RestClient geolocationRestClient;
    private final Optional<Country> localNetworkFallbackCountry;

    public HttpGeolocationAdapter(RestClient geolocationRestClient,
                                  @Value("${app.geolocation.local-fallback-country:}") String localFallbackCountryCode) {
        this.geolocationRestClient = Objects.requireNonNull(geolocationRestClient, "geolocationRestClient");
        this.localNetworkFallbackCountry = parseFallbackCountry(localFallbackCountryCode);
    }

    @Override
    @Cacheable(value = CACHE_NAME, key = "#ip.value()")
    public Country resolveCountry(IpAddress ip) {
        return resolveLocalNetworkFallback(ip).orElseGet(() -> queryRemote(ip));
    }

    private Optional<Country> resolveLocalNetworkFallback(IpAddress ip) {
        if (ip.isPubliclyRouteable()) {
            return Optional.empty();
        }
        return localNetworkFallbackCountry;
    }

    private Country queryRemote(IpAddress ip) {
        IpApiResponse response = callRemote(ip);
        validateResponse(ip, response);
        return Country.of(response.countryCode());
    }

    private IpApiResponse callRemote(IpAddress ip) {
        try {
            return geolocationRestClient.get()
                .uri("/json/{ip}?fields=status,countryCode,message", ip.value())
                .retrieve()
                .body(IpApiResponse.class);
        } catch (RestClientException ex) {
            throw new GeolocationUnavailableException(ip.value(), ex);
        }
    }

    private void validateResponse(IpAddress ip, IpApiResponse response) {
        if (response == null
            || !OK_STATUS.equalsIgnoreCase(response.status())
            || response.countryCode() == null
            || response.countryCode().isBlank()) {
            throw new GeolocationUnavailableException(ip.value());
        }
    }

    private static Optional<Country> parseFallbackCountry(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(Country.of(rawCode));
    }
}
