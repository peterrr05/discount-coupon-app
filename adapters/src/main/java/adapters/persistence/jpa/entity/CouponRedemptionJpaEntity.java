package adapters.persistence.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
    name = "coupon_redemption",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_redemption_per_user",
        columnNames = {"coupon_code", "user_id"}),
    indexes = @Index(name = "ix_redemption_coupon_code", columnList = "coupon_code"))
public class CouponRedemptionJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "coupon_code", nullable = false, length = 64)
    private String couponCode;

    @Column(name = "user_id", nullable = false, length = 128)
    private String userId;

    @Column(name = "redeemed_at", nullable = false)
    private Instant redeemedAt;

    protected CouponRedemptionJpaEntity() {
    }

    public CouponRedemptionJpaEntity(String couponCode, String userId, Instant redeemedAt) {
        this.couponCode = couponCode;
        this.userId = userId;
        this.redeemedAt = redeemedAt;
    }

    public Long getId() {
        return id;
    }

    public String getCouponCode() {
        return couponCode;
    }

    public String getUserId() {
        return userId;
    }

    public Instant getRedeemedAt() {
        return redeemedAt;
    }
}
