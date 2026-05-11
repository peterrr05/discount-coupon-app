package core.model;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public final class Country {

    private static final Pattern ISO_3166_ALPHA_2 = Pattern.compile("^[A-Z]{2}$");

    private final String isoCode;

    private Country(String isoCode) {
        this.isoCode = isoCode;
    }

    public static Country of(String rawCode) {
        String normalized = normalize(rawCode);
        validateFormat(normalized);
        return new Country(normalized);
    }

    public String isoCode() {
        return isoCode;
    }

    private static String normalize(String rawCode) {
        requireNonBlank(rawCode);
        return rawCode.trim().toUpperCase(Locale.ROOT);
    }

    private static void requireNonBlank(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw new IllegalArgumentException("Country code must not be blank");
        }
    }

    private static void validateFormat(String normalized) {
        if (!ISO_3166_ALPHA_2.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                "Country code must follow ISO 3166-1 alpha-2 format (got " + normalized + ")");
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Country that)) {
            return false;
        }
        return isoCode.equals(that.isoCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(isoCode);
    }

    @Override
    public String toString() {
        return isoCode;
    }
}
