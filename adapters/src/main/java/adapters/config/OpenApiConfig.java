package adapters.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI discountCouponOpenApi() {
        return new OpenAPI().info(new Info()
            .title("Discount Coupon Service API")
            .description("REST endpoints for creating and redeeming discount coupons.")
            .version("v1")
            .contact(new Contact().name("Backend team"))
            .license(new License().name("Apache 2.0")));
    }
}
