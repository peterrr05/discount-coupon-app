package core.model;

import java.time.Instant;
import java.util.Objects;

public final class CouponRedemption {

    private final CouponCode couponCode;
    private final UserId userId;
    private final Instant redeemedAt;

    private CouponRedemption(CouponCode couponCode, UserId userId, Instant redeemedAt) {
        this.couponCode = Objects.requireNonNull(couponCode, "couponCode");
        this.userId = Objects.requireNonNull(userId, "userId");
        this.redeemedAt = Objects.requireNonNull(redeemedAt, "redeemedAt");
    }

    public static CouponRedemption record(CouponCode couponCode, UserId userId, Instant redeemedAt) {
        return new CouponRedemption(couponCode, userId, redeemedAt);
    }

    public CouponCode couponCode() {
        return couponCode;
    }

    public UserId userId() {
        return userId;
    }

    public Instant redeemedAt() {
        return redeemedAt;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CouponRedemption that)) {
            return false;
        }
        return couponCode.equals(that.couponCode) && userId.equals(that.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(couponCode, userId);
    }
}
