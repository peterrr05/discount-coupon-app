package usecases.api;

public record CreateCouponCommand(String rawCode, int maxUses, String rawCountry) {
}
