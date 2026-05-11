package app.integration;

import app.App;
import core.model.Country;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import usecases.spi.GeolocationSpiPort;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = {App.class, ActuatorEndpointsIT.StubGeolocationConfig.class})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ActuatorEndpointsIT {

    @Autowired
    private MockMvc mockMvc;

    @TestConfiguration
    static class StubGeolocationConfig {
        @Bean
        @Primary
        GeolocationSpiPort stubGeolocation() {
            return ip -> Country.of("PL");
        }
    }

    @Test
    void givenRunningApplicationWhenGetHealthThenReturnsUpStatus() throws Exception {
        mockMvc.perform(get("/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void givenRunningApplicationWhenGetLivenessProbeThenReturnsUpStatus() throws Exception {
        mockMvc.perform(get("/actuator/health/liveness"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void givenRunningApplicationWhenGetReadinessProbeThenReturnsUpStatus() throws Exception {
        mockMvc.perform(get("/actuator/health/readiness"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void givenRunningApplicationWhenGetMetricsThenExposesAvailableMetricsList() throws Exception {
        mockMvc.perform(get("/actuator/metrics"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.names").exists());
    }

    @Test
    void givenRunningApplicationWhenGetPrometheusThenReturnsTextWithProcessUptime() throws Exception {
        mockMvc.perform(get("/actuator/prometheus"))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type",
                anyOf(
                    containsString("text/plain"),
                    containsString("openmetrics"))))
            .andExpect(content().string(containsString("process_uptime_seconds")));
    }

    @Test
    void givenSecurityHeadersConfiguredWhenGetHealthThenResponseIncludesHardenedHeaders() throws Exception {
        mockMvc.perform(get("/actuator/health"))
            .andExpect(status().isOk())
            .andExpect(header().string("X-Content-Type-Options", equalTo("nosniff")))
            .andExpect(header().string("X-Frame-Options", equalTo("DENY")))
            .andExpect(header().string("Referrer-Policy", equalTo("no-referrer")))
            .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")));
    }
}
