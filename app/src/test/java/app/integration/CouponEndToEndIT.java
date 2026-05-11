package app.integration;

import adapters.persistence.jpa.repository.CouponJpaRepository;
import adapters.persistence.jpa.repository.CouponRedemptionJpaRepository;
import app.App;
import com.fasterxml.jackson.databind.ObjectMapper;
import core.model.Country;
import core.model.IpAddress;
import org.junit.jupiter.api.BeforeEach;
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
import usecases.exception.GeolocationUnavailableException;
import usecases.spi.GeolocationSpiPort;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = {App.class, CouponEndToEndIT.ConfigurableGeolocationConfig.class})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CouponEndToEndIT {

    private static final String COUPON_CODE = "E2ECODE";
    private static final String COUPON_COUNTRY = "PL";
    private static final String FOREIGN_COUNTRY = "DE";
    private static final int MAX_USES = 2;
    private static final String CLIENT_IP = "203.0.113.10";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CouponJpaRepository couponRepository;

    @Autowired
    private CouponRedemptionJpaRepository redemptionRepository;

    @Autowired
    private ConfigurableGeolocationStub geolocationStub;

    @TestConfiguration
    static class ConfigurableGeolocationConfig {
        @Bean
        @Primary
        ConfigurableGeolocationStub geolocationStub() {
            return new ConfigurableGeolocationStub();
        }
    }

    static class ConfigurableGeolocationStub implements GeolocationSpiPort {

        private final AtomicReference<String> countryToReturn = new AtomicReference<>("PL");
        private final AtomicReference<Boolean> failNext = new AtomicReference<>(false);

        @Override
        public Country resolveCountry(IpAddress ip) {
            if (Boolean.TRUE.equals(failNext.get())) {
                throw new GeolocationUnavailableException(ip.value());
            }
            return Country.of(countryToReturn.get());
        }

        void returnCountry(String iso) {
            countryToReturn.set(iso);
            failNext.set(false);
        }

        void simulateOutage() {
            failNext.set(true);
        }
    }

    @BeforeEach
    void resetState() {
        redemptionRepository.deleteAll();
        couponRepository.deleteAll();
        geolocationStub.returnCountry(COUPON_COUNTRY);
    }

    @Test
    void givenValidPayloadWhenCreateCouponThenReturnsCreated() throws Exception {
        performCreateCoupon(COUPON_CODE, MAX_USES, COUPON_COUNTRY)
            .andExpect(status().isCreated())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.code").value(COUPON_CODE))
            .andExpect(jsonPath("$.maxUses").value(MAX_USES))
            .andExpect(jsonPath("$.currentUses").value(0))
            .andExpect(jsonPath("$.country").value(COUPON_COUNTRY));
    }

    @Test
    void givenExistingCodeWhenCreateCouponThenReturnsConflictDuplicate() throws Exception {
        performCreateCoupon(COUPON_CODE, MAX_USES, COUPON_COUNTRY).andExpect(status().isCreated());

        performCreateCoupon(COUPON_CODE, MAX_USES, COUPON_COUNTRY)
            .andExpect(status().isConflict())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errorCode").value("DUPLICATE_COUPON_CODE"))
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.couponCode").value(COUPON_CODE));
    }

    @Test
    void givenInvalidPayloadWhenCreateCouponThenReturnsBadRequest() throws Exception {
        String invalidBody = objectMapper.writeValueAsString(Map.of(
            "code", "",
            "maxUses", 0,
            "country", "INVALID"));

        mockMvc.perform(post("/api/v1/coupons")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidBody))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void givenMatchingCountryWhenRedeemThenReturnsCreated() throws Exception {
        performCreateCoupon(COUPON_CODE, MAX_USES, COUPON_COUNTRY).andExpect(status().isCreated());

        performRedeem(COUPON_CODE, "user-success")
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.couponCode").value(COUPON_CODE))
            .andExpect(jsonPath("$.userId").value("user-success"))
            .andExpect(jsonPath("$.redeemedAt").exists());
    }

    @Test
    void givenUnknownCodeWhenRedeemThenReturnsNotFound() throws Exception {
        performRedeem("NOSUCHCODE", "user-x")
            .andExpect(status().isNotFound())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
            .andExpect(jsonPath("$.errorCode").value("COUPON_NOT_FOUND"))
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.instance").value(containsString("/api/v1/coupons/NOSUCHCODE/redemptions")));
    }

    @Test
    void givenSameUserRedeemsTwiceWhenRedeemThenReturnsConflictAlreadyRedeemed() throws Exception {
        performCreateCoupon(COUPON_CODE, MAX_USES, COUPON_COUNTRY).andExpect(status().isCreated());
        performRedeem(COUPON_CODE, "user-repeat").andExpect(status().isCreated());

        performRedeem(COUPON_CODE, "user-repeat")
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.errorCode").value("ALREADY_REDEEMED_BY_USER"))
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.userId").value("user-repeat"))
            .andExpect(jsonPath("$.couponCode").value(COUPON_CODE));
    }

    @Test
    void givenMismatchedCountryWhenRedeemThenReturnsForbidden() throws Exception {
        performCreateCoupon(COUPON_CODE, MAX_USES, COUPON_COUNTRY).andExpect(status().isCreated());
        geolocationStub.returnCountry(FOREIGN_COUNTRY);

        performRedeem(COUPON_CODE, "user-foreign")
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.errorCode").value("COUNTRY_NOT_ALLOWED"))
            .andExpect(jsonPath("$.status").value(403))
            .andExpect(jsonPath("$.requiredCountry").value(COUPON_COUNTRY))
            .andExpect(jsonPath("$.callerCountry").value(FOREIGN_COUNTRY));
    }

    @Test
    void givenGeolocationOutageWhenRedeemThenReturnsServiceUnavailable() throws Exception {
        performCreateCoupon(COUPON_CODE, MAX_USES, COUPON_COUNTRY).andExpect(status().isCreated());
        geolocationStub.simulateOutage();

        performRedeem(COUPON_CODE, "user-outage")
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.errorCode").value("GEOLOCATION_UNAVAILABLE"))
            .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    void givenExhaustedCouponWhenRedeemThenReturnsConflictExhausted() throws Exception {
        performCreateCoupon(COUPON_CODE, MAX_USES, COUPON_COUNTRY).andExpect(status().isCreated());
        for (int userIndex = 0; userIndex < MAX_USES; userIndex++) {
            performRedeem(COUPON_CODE, "user-" + userIndex).andExpect(status().isCreated());
        }

        performRedeem(COUPON_CODE, "user-overflow")
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.errorCode").value("COUPON_EXHAUSTED"))
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.couponCode").value(COUPON_CODE));
    }

    private org.springframework.test.web.servlet.ResultActions performCreateCoupon(String code,
                                                                                   int maxUses,
                                                                                   String country) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
            "code", code,
            "maxUses", maxUses,
            "country", country));
        return mockMvc.perform(post("/api/v1/coupons")
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
    }

    private org.springframework.test.web.servlet.ResultActions performRedeem(String code,
                                                                             String userId) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("userId", userId));
        return mockMvc.perform(post("/api/v1/coupons/{code}/redemptions", code)
            .header("X-Forwarded-For", CLIENT_IP)
            .contentType(MediaType.APPLICATION_JSON)
            .content(body));
    }
}
