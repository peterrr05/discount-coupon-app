package adapters.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Request body for redeeming a coupon")
public record RedeemCouponRequest(

    @Schema(example = "user-42", description = "Caller identifier (any non-blank string)")
    @NotBlank
    @Size(min = 1, max = 128)
    String userId
) {
}
