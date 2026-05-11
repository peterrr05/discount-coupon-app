package core.model;

import java.util.Objects;

public final class CurrentUses {

    public static final int MINIMUM = 0;

    private final int value;

    private CurrentUses(int value) {
        this.value = value;
    }

    public static CurrentUses zero() {
        return new CurrentUses(MINIMUM);
    }

    public static CurrentUses of(int value) {
        validateNonNegative(value);
        return new CurrentUses(value);
    }

    public int value() {
        return value;
    }

    public CurrentUses increment() {
        return new CurrentUses(value + 1);
    }

    public boolean hasReached(MaxUses maxUses) {
        return value >= maxUses.value();
    }

    private static void validateNonNegative(int value) {
        if (value < MINIMUM) {
            throw new IllegalArgumentException(
                "Current uses must not be negative (got " + value + ")");
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CurrentUses that)) {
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
