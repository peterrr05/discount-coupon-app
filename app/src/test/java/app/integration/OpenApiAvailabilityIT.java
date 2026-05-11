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

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = {App.class, OpenApiAvailabilityIT.StubGeolocationConfig.class})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiAvailabilityIT {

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
    void givenRunningAppWhenGetSwaggerUiHtmlThenRedirectsToSwaggerUiIndex() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
            .andExpect(status().is3xxRedirection())
            .andExpect(redirectedUrl("/swagger-ui/index.html"));
    }

    @Test
    void givenRunningAppWhenGetSwaggerUiIndexThenReturnsOk() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Type", containsString("text/html")));
    }

    @Test
    void givenRunningAppWhenGetOpenApiDocsThenReturnsOpenApiDocument() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.openapi").exists())
            .andExpect(jsonPath("$.paths['/api/v1/coupons']").exists())
            .andExpect(jsonPath("$.paths['/api/v1/coupons/{code}/redemptions']").exists());
    }
}
