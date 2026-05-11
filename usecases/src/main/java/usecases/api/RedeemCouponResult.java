package usecases.api;

import java.time.Instant;

public record RedeemCouponResult(String couponCode, String userId, Instant redeemedAt) {
}
