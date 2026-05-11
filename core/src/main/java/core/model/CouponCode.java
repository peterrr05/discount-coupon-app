package core.model;

import java.util.Objects;
import java.util.regex.Pattern;

public final class CouponCode {

    private static final int MIN_LENGTH = 1;
    private static final int MAX_LENGTH = 64;
    private static final Pattern ALLOWED_CHARACTERS = Pattern.compile("^[A-Z0-9_-]+$");

    private final String normalizedValue;

    private CouponCode(String normalizedValue) {
        this.normalizedValue = normalizedValue;
    }

    public static CouponCode of(String rawValue) {
        String normalized = normalize(rawValue);
        validateLength(normalized);
        validateAllowedCharacters(normalized);
        return new CouponCode(normalized);
    }

    public String value() {
        return normalizedValue;
    }

    private static String normalize(String rawValue) {
        requireNonBlank(rawValue);
        return rawValue.trim().toUpperCase(java.util.Locale.ROOT);
    }

    private static void requireNonBlank(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            throw new IllegalArgumentException("Coupon code must not be blank");
        }
    }

    private static void validateLength(String normalized) {
        if (normalized.length() < MIN_LENGTH || normalized.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                "Coupon code length must be between " + MIN_LENGTH + " and " + MAX_LENGTH);
        }
    }

    private static void validateAllowedCharacters(String normalized) {
        if (!ALLOWED_CHARACTERS.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                "Coupon code may only contain ASCII letters, digits, dashes and underscores");
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CouponCode that)) {
            return false;
        }
        return normalizedValue.equals(that.normalizedValue);
    }

    @Override
    public int hashCode() {
        return Objects.hash(normalizedValue);
    }

    @Override
    public String toString() {
        return normalizedValue;
    }
}
