package adapters.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Confirmation of a successful coupon redemption")
public record RedeemCouponResponse(
    String couponCode,
    String userId,
    Instant redeemedAt
) {
}
