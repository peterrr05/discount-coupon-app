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
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import usecases.spi.GeolocationSpiPort;

import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
    classes = {App.class, RateLimitFilterIntegrationIT.StubGeolocationConfig.class},
    properties = "app.rate-limit.requests-per-minute=3")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RateLimitFilterIntegrationIT {

    private static final String RATE_LIMITED_CLIENT_IP = "203.0.113.55";
    private static final String OTHER_CLIENT_IP = "198.51.100.77";
    private static final int ALLOWED_REQUESTS = 3;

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
    void givenRequestsWithinLimitWhenIssuedFromSameIpThenAllSucceedWithRemainingHeader() throws Exception {
        for (int requestIndex = 0; requestIndex < ALLOWED_REQUESTS; requestIndex++) {
            createCouponAs(RATE_LIMITED_CLIENT_IP, "RATE_" + requestIndex)
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Rate-Limit-Remaining", notNullValue()));
        }
    }

    @Test
    void givenLimitExceededFromSingleIpWhenAdditionalRequestThenReturnsTooManyRequestsProblem() throws Exception {
        for (int requestIndex = 0; requestIndex < ALLOWED_REQUESTS; requestIndex++) {
            createCouponAs(RATE_LIMITED_CLIENT_IP, "LIMIT_" + requestIndex)
                .andExpect(status().isCreated());
        }

        createCouponAs(RATE_LIMITED_CLIENT_IP, "OVERFLOW_CODE")
            .andExpect(status().isTooManyRequests())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(header().string("Retry-After", notNullValue()))
            .andExpect(jsonPath("$.errorCode").value("RATE_LIMIT_EXCEEDED"))
            .andExpect(jsonPath("$.status").value(429))
            .andExpect(jsonPath("$.retryAfterSeconds").exists());
    }

    @Test
    void givenOneIpExhaustedLimitWhenOtherIpCallsThenItRemainsAllowed() throws Exception {
        for (int requestIndex = 0; requestIndex < ALLOWED_REQUESTS; requestIndex++) {
            createCouponAs(RATE_LIMITED_CLIENT_IP, "ISOLATION_" + requestIndex)
                .andExpect(status().isCreated());
        }
        createCouponAs(RATE_LIMITED_CLIENT_IP, "ISOLATION_OVER")
            .andExpect(status().isTooManyRequests());

        createCouponAs(OTHER_CLIENT_IP, "OTHER_IP_OK")
            .andExpect(status().isCreated());
    }

    @Test
    void givenActuatorPathWhenCalledRepeatedlyBeyondLimitThenNeverThrottled() throws Exception {
        int callsBeyondLimit = ALLOWED_REQUESTS + 5;
        for (int requestIndex = 0; requestIndex < callsBeyondLimit; requestIndex++) {
            mockMvc.perform(get("/actuator/health")
                    .header("X-Forwarded-For", RATE_LIMITED_CLIENT_IP))
                .andExpect(status().isOk());
        }
    }

    @Test
    void givenSwaggerPathWhenCalledRepeatedlyBeyondLimitThenNeverThrottled() throws Exception {
        int callsBeyondLimit = ALLOWED_REQUESTS + 3;
        for (int requestIndex = 0; requestIndex < callsBeyondLimit; requestIndex++) {
            mockMvc.perform(get("/v3/api-docs")
                    .header("X-Forwarded-For", RATE_LIMITED_CLIENT_IP))
                .andExpect(status().isOk());
        }
    }

    private ResultActions createCouponAs(String clientIp, String couponCode) throws Exception {
        String body = "{\"code\":\"" + couponCode + "\",\"maxUses\":5,\"country\":\"PL\"}";
        return mockMvc.perform(post("/api/v1/coupons")
            .header("X-Forwarded-For", clientIp)
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
    }
}
