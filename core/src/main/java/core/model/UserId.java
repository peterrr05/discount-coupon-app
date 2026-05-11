package core.model;

import java.util.Objects;

public final class UserId {

    private static final int MIN_LENGTH = 1;
    private static final int MAX_LENGTH = 128;

    private final String value;

    private UserId(String value) {
        this.value = value;
    }

    public static UserId of(String rawValue) {
        String normalized = normalize(rawValue);
        validateLength(normalized);
        return new UserId(normalized);
    }

    public String value() {
        return value;
    }

    private static String normalize(String rawValue) {
        requireNonBlank(rawValue);
        return rawValue.trim();
    }

    private static void requireNonBlank(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            throw new IllegalArgumentException("User id must not be blank");
        }
    }

    private static void validateLength(String normalized) {
        if (normalized.length() < MIN_LENGTH || normalized.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                "User id length must be between " + MIN_LENGTH + " and " + MAX_LENGTH);
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof UserId that)) {
            return false;
        }
        return value.equals(that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
