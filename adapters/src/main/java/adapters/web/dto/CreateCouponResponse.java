package adapters.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Coupon as returned by the API after creation")
public record CreateCouponResponse(
    String code,
    Instant createdAt,
    int maxUses,
    int currentUses,
    String country
) {
}
