package adapters.web;

import adapters.web.exception.GlobalExceptionHandler;
import adapters.web.exception.ProblemDetailFactory;
import adapters.web.filter.ClientIpResolver;
import adapters.web.mapper.CouponWebMapper;
import core.model.Coupon;
import core.model.CouponCode;
import core.model.Country;
import core.model.MaxUses;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import usecases.api.CreateCouponApiPort;
import usecases.api.RedeemCouponApiPort;
import usecases.api.RedeemCouponResult;
import usecases.exception.AlreadyRedeemedByUserException;
import usecases.exception.CountryNotAllowedException;
import usecases.exception.CouponExhaustedException;
import usecases.exception.CouponNotFoundException;
import usecases.exception.DuplicateCouponCodeException;
import usecases.exception.GeolocationUnavailableException;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CouponController.class)
@org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc(addFilters = false)
@Import({GlobalExceptionHandler.class,
    ProblemDetailFactory.class,
    CouponWebMapper.class,
    ClientIpResolver.class,
    CouponControllerTest.TestConfig.class})
class CouponControllerTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-05-11T10:15:30Z");

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CreateCouponApiPort createCouponApiPort;

    @MockBean
    private RedeemCouponApiPort redeemCouponApiPort;

    @TestConfiguration
    static class TestConfig {
        @Bean
        io.micrometer.core.instrument.MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }
    }

    @Test
    void givenValidCreateRequestWhenPostThenReturnsCreated() throws Exception {
        // given
        Coupon coupon = Coupon.create(CouponCode.of("WIOSNA"), Country.of("PL"), MaxUses.of(100), FIXED_INSTANT);
        given(createCouponApiPort.create(any())).willReturn(coupon);

        // when / then
        mockMvc.perform(post("/api/v1/coupons")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"WIOSNA\",\"maxUses\":100,\"country\":\"PL\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.code").value("WIOSNA"))
            .andExpect(jsonPath("$.maxUses").value(100))
            .andExpect(jsonPath("$.country").value("PL"));
    }

    @Test
    void givenBlankCodeWhenPostThenReturnsValidationProblem() throws Exception {
        mockMvc.perform(post("/api/v1/coupons")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"\",\"maxUses\":100,\"country\":\"PL\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }

    @Test
    void givenMalformedBodyWhenPostThenReturnsValidationProblem() throws Exception {
        mockMvc.perform(post("/api/v1/coupons")
                .contentType(MediaType.APPLICATION_JSON)
                .content("not-json"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }

    @Test
    void givenDuplicateCodeWhenPostThenReturnsConflictProblem() throws Exception {
        willThrow(new DuplicateCouponCodeException("WIOSNA"))
            .given(createCouponApiPort).create(any());

        mockMvc.perform(post("/api/v1/coupons")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"WIOSNA\",\"maxUses\":100,\"country\":\"PL\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.errorCode").value("DUPLICATE_COUPON_CODE"));
    }

    @Test
    void givenValidRedeemRequestWhenPostThenReturnsCreated() throws Exception {
        given(redeemCouponApiPort.redeem(any()))
            .willReturn(new RedeemCouponResult("WIOSNA", "user-42", FIXED_INSTANT));

        mockMvc.perform(post("/api/v1/coupons/WIOSNA/redemptions")
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Forwarded-For", "203.0.113.10")
                .content("{\"userId\":\"user-42\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.couponCode").value("WIOSNA"))
            .andExpect(jsonPath("$.userId").value("user-42"));
    }

    @Test
    void givenUnknownCouponWhenRedeemThenReturnsNotFound() throws Exception {
        willThrow(new CouponNotFoundException("UNKNOWN"))
            .given(redeemCouponApiPort).redeem(any());

        mockMvc.perform(post("/api/v1/coupons/UNKNOWN/redemptions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"user-42\"}"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.errorCode").value("COUPON_NOT_FOUND"));
    }

    @Test
    void givenExhaustedCouponWhenRedeemThenReturnsConflict() throws Exception {
        willThrow(new CouponExhaustedException("WIOSNA"))
            .given(redeemCouponApiPort).redeem(any());

        mockMvc.perform(post("/api/v1/coupons/WIOSNA/redemptions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"user-42\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.errorCode").value("COUPON_EXHAUSTED"));
    }

    @Test
    void givenCountryMismatchWhenRedeemThenReturnsForbidden() throws Exception {
        willThrow(new CountryNotAllowedException("WIOSNA", "DE", "PL"))
            .given(redeemCouponApiPort).redeem(any());

        mockMvc.perform(post("/api/v1/coupons/WIOSNA/redemptions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"user-42\"}"))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.errorCode").value("COUNTRY_NOT_ALLOWED"));
    }

    @Test
    void givenAlreadyRedeemedWhenRedeemThenReturnsConflict() throws Exception {
        willThrow(new AlreadyRedeemedByUserException("WIOSNA", "user-42"))
            .given(redeemCouponApiPort).redeem(any());

        mockMvc.perform(post("/api/v1/coupons/WIOSNA/redemptions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"user-42\"}"))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.errorCode").value("ALREADY_REDEEMED_BY_USER"));
    }

    @Test
    void givenGeolocationFailureWhenRedeemThenReturnsServiceUnavailable() throws Exception {
        willThrow(new GeolocationUnavailableException("203.0.113.10"))
            .given(redeemCouponApiPort).redeem(any());

        mockMvc.perform(post("/api/v1/coupons/WIOSNA/redemptions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"user-42\"}"))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.errorCode").value("GEOLOCATION_UNAVAILABLE"));
    }

    @Test
    void givenBlankUserIdWhenRedeemThenReturnsValidationProblem() throws Exception {
        mockMvc.perform(post("/api/v1/coupons/WIOSNA/redemptions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userId\":\"\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"));
    }
}
