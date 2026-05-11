package adapters.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Request body for creating a new discount coupon")
public record CreateCouponRequest(

    @Schema(example = "WIOSNA", description = "Unique coupon code. Case-insensitive.")
    @NotBlank
    @Size(min = 1, max = 64)
    @Pattern(regexp = "^[A-Za-z0-9_-]+$",
        message = "Coupon code may only contain ASCII letters, digits, dashes and underscores")
    String code,

    @Schema(example = "100", description = "Maximum number of times the coupon may be redeemed")
    @Min(1)
    @Max(10_000_000)
    int maxUses,

    @Schema(example = "PL", description = "ISO 3166-1 alpha-2 country code")
    @NotBlank
    @Pattern(regexp = "^[A-Za-z]{2}$", message = "Country must be ISO 3166-1 alpha-2")
    String country
) {
}
