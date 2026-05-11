package core.model;

import java.util.Objects;

public final class MaxUses {

    public static final int MINIMUM = 1;
    public static final int HARD_CEILING = 10_000_000;

    private final int value;

    private MaxUses(int value) {
        this.value = value;
    }

    public static MaxUses of(int value) {
        validateLowerBound(value);
        validateUpperBound(value);
        return new MaxUses(value);
    }

    public int value() {
        return value;
    }

    private static void validateLowerBound(int value) {
        if (value < MINIMUM) {
            throw new IllegalArgumentException(
                "Max uses must be at least " + MINIMUM + " (got " + value + ")");
        }
    }

    private static void validateUpperBound(int value) {
        if (value > HARD_CEILING) {
            throw new IllegalArgumentException(
                "Max uses must not exceed " + HARD_CEILING + " (got " + value + ")");
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof MaxUses that)) {
            return false;
        }
        return value == that.value;
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }

    @Override
    public String toString() {
        return Integer.toString(value);
    }
}
