package adapters.persistence.jpa.mapper;

import adapters.persistence.jpa.entity.CouponJpaEntity;
import adapters.persistence.jpa.entity.CouponRedemptionJpaEntity;
import core.model.Coupon;
import core.model.CouponCode;
import core.model.CouponRedemption;
import core.model.Country;
import core.model.MaxUses;
import core.model.UserId;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class CouponPersistenceMapperTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-05-11T10:15:30Z");

    private final CouponPersistenceMapper mapper = new CouponPersistenceMapper();

    @Test
    void givenDomainCouponWhenToEntityThenAllFieldsCopied() {
        // given
        Coupon coupon = Coupon.create(
            CouponCode.of("WIOSNA"),
            Country.of("PL"),
            MaxUses.of(50),
            FIXED_INSTANT);

        // when
        CouponJpaEntity entity = mapper.toEntity(coupon);

        // then
        assertThat(entity.getCode()).isEqualTo("WIOSNA");
        assertThat(entity.getCountry()).isEqualTo("PL");
        assertThat(entity.getMaxUses()).isEqualTo(50);
        assertThat(entity.getCurrentUses()).isZero();
        assertThat(entity.getCreatedAt()).isEqualTo(FIXED_INSTANT);
    }

    @Test
    void givenCouponEntityWhenToDomainThenAllFieldsCopied() {
        // given
        CouponJpaEntity entity = new CouponJpaEntity("LATO", FIXED_INSTANT, 20, 5, "DE");

        // when
        Coupon coupon = mapper.toDomain(entity);

        // then
        assertThat(coupon.code().value()).isEqualTo("LATO");
        assertThat(coupon.country().isoCode()).isEqualTo("DE");
        assertThat(coupon.maxUses().value()).isEqualTo(20);
        assertThat(coupon.currentUses().value()).isEqualTo(5);
        assertThat(coupon.createdAt()).isEqualTo(FIXED_INSTANT);
    }

    @Test
    void givenRedemptionWhenToEntityThenAllFieldsCopied() {
        // given
        CouponRedemption redemption = CouponRedemption.record(
            CouponCode.of("WIOSNA"), UserId.of("user-42"), FIXED_INSTANT);

        // when
        CouponRedemptionJpaEntity entity = mapper.toEntity(redemption);

        // then
        assertThat(entity.getCouponCode()).isEqualTo("WIOSNA");
        assertThat(entity.getUserId()).isEqualTo("user-42");
        assertThat(entity.getRedeemedAt()).isEqualTo(FIXED_INSTANT);
    }

    @Test
    void givenRedemptionEntityWhenToDomainThenAllFieldsCopied() {
        // given
        CouponRedemptionJpaEntity entity =
            new CouponRedemptionJpaEntity("WIOSNA", "user-42", FIXED_INSTANT);

        // when
        CouponRedemption redemption = mapper.toDomain(entity);

        // then
        assertThat(redemption.couponCode().value()).isEqualTo("WIOSNA");
        assertThat(redemption.userId().value()).isEqualTo("user-42");
        assertThat(redemption.redeemedAt()).isEqualTo(FIXED_INSTANT);
    }
}
