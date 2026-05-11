package core.model;

import java.util.Objects;
import java.util.regex.Pattern;

public final class IpAddress {

    private static final Pattern IPV4 = Pattern.compile(
        "^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$");

    private static final Pattern IPV6 = Pattern.compile(
        "^(?:[0-9a-fA-F]{1,4}:){7}[0-9a-fA-F]{1,4}$"
            + "|^::(?:[0-9a-fA-F]{1,4}:){0,6}[0-9a-fA-F]{1,4}$"
            + "|^(?:[0-9a-fA-F]{1,4}:){1,6}(?::[0-9a-fA-F]{1,4}){1,6}$"
            + "|^(?:[0-9a-fA-F]{1,4}:){1,7}:$"
            + "|^::$");

    private final String value;

    private IpAddress(String value) {
        this.value = value;
    }

    public static IpAddress of(String rawValue) {
        String normalized = normalize(rawValue);
        validateFormat(normalized);
        return new IpAddress(normalized);
    }

    public String value() {
        return value;
    }

    public boolean isPubliclyRouteable() {
        return !isLoopback() && !isPrivateIpv4() && !isLinkLocalOrUniqueLocalIpv6();
    }

    private boolean isLoopback() {
        return value.equals("::1") || value.startsWith("127.");
    }

    private boolean isPrivateIpv4() {
        if (value.startsWith("10.") || value.startsWith("192.168.")) {
            return true;
        }
        if (value.startsWith("172.")) {
            int secondOctet = secondOctet();
            return secondOctet >= 16 && secondOctet <= 31;
        }
        return false;
    }

    private int secondOctet() {
        int firstDot = value.indexOf('.');
        int secondDot = value.indexOf('.', firstDot + 1);
        return Integer.parseInt(value.substring(firstDot + 1, secondDot));
    }

    private boolean isLinkLocalOrUniqueLocalIpv6() {
        String lower = value.toLowerCase();
        return lower.startsWith("fe80:") || lower.startsWith("fc") || lower.startsWith("fd");
    }

    private static String normalize(String rawValue) {
        requireNonBlank(rawValue);
        return rawValue.trim();
    }

    private static void requireNonBlank(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            throw new IllegalArgumentException("IP address must not be blank");
        }
    }

    private static void validateFormat(String normalized) {
        if (!IPV4.matcher(normalized).matches() && !IPV6.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                "IP address must be a valid IPv4 or IPv6 address (got " + normalized + ")");
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof IpAddress that)) {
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
