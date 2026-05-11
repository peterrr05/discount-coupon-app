package adapters.persistence.jpa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(name = "coupon", uniqueConstraints = @UniqueConstraint(name = "uk_coupon_code", columnNames = "code"))
public class CouponJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code", nullable = false, length = 64)
    private String code;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "max_uses", nullable = false)
    private int maxUses;

    @Column(name = "current_uses", nullable = false)
    private int currentUses;

    @Column(name = "country", nullable = false, length = 2)
    private String country;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected CouponJpaEntity() {
    }

    public CouponJpaEntity(String code,
                           Instant createdAt,
                           int maxUses,
                           int currentUses,
                           String country) {
        this.code = code;
        this.createdAt = createdAt;
        this.maxUses = maxUses;
        this.currentUses = currentUses;
        this.country = country;
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public int getMaxUses() {
        return maxUses;
    }

    public int getCurrentUses() {
        return currentUses;
    }

    public String getCountry() {
        return country;
    }

    public long getVersion() {
        return version;
    }

    public void setCurrentUses(int currentUses) {
        this.currentUses = currentUses;
    }
}
