package usecases.api;

public record RedeemCouponCommand(String rawCode, String rawUserId, String rawIp) {
}
