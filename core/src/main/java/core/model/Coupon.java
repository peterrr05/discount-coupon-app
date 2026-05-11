package core.model;

import java.time.Instant;
import java.util.Objects;

public final class Coupon {

    private final CouponCode code;
    private final Country country;
    private final MaxUses maxUses;
    private final CurrentUses currentUses;
    private final Instant createdAt;
    private final long version;

    private Coupon(CouponCode code,
                   Country country,
                   MaxUses maxUses,
                   CurrentUses currentUses,
                   Instant createdAt,
                   long version) {
        this.code = Objects.requireNonNull(code, "code");
        this.country = Objects.requireNonNull(country, "country");
        this.maxUses = Objects.requireNonNull(maxUses, "maxUses");
        this.currentUses = Objects.requireNonNull(currentUses, "currentUses");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.version = version;
    }

    public static Coupon create(CouponCode code, Country country, MaxUses maxUses, Instant createdAt) {
        return new Coupon(code, country, maxUses, CurrentUses.zero(), createdAt, 0L);
    }

    public static Coupon rehydrate(CouponCode code,
                                   Country country,
                                   MaxUses maxUses,
                                   CurrentUses currentUses,
                                   Instant createdAt,
                                   long version) {
        return new Coupon(code, country, maxUses, currentUses, createdAt, version);
    }

    public Coupon withIncrementedUses() {
        if (isExhausted()) {
            throw new IllegalStateException("Coupon " + code + " has reached its maximum uses");
        }
        return new Coupon(code, country, maxUses, currentUses.increment(), createdAt, version);
    }

    public boolean isExhausted() {
        return currentUses.hasReached(maxUses);
    }

    public boolean isAllowedFor(Country callerCountry) {
        return country.equals(callerCountry);
    }

    public CouponCode code() {
        return code;
    }

    public Country country() {
        return country;
    }

    public MaxUses maxUses() {
        return maxUses;
    }

    public CurrentUses currentUses() {
        return currentUses;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public long version() {
        return version;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Coupon that)) {
            return false;
        }
        return code.equals(that.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code);
    }
}
