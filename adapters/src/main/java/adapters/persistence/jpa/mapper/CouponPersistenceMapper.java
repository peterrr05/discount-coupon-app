package adapters.persistence.jpa.mapper;

import adapters.persistence.jpa.entity.CouponJpaEntity;
import adapters.persistence.jpa.entity.CouponRedemptionJpaEntity;
import core.model.Coupon;
import core.model.CouponCode;
import core.model.CouponRedemption;
import core.model.Country;
import core.model.CurrentUses;
import core.model.MaxUses;
import core.model.UserId;
import org.springframework.stereotype.Component;

@Component
public class CouponPersistenceMapper {

    public Coupon toDomain(CouponJpaEntity entity) {
        return Coupon.rehydrate(
            CouponCode.of(entity.getCode()),
            Country.of(entity.getCountry()),
            MaxUses.of(entity.getMaxUses()),
            CurrentUses.of(entity.getCurrentUses()),
            entity.getCreatedAt(),
            entity.getVersion());
    }

    public CouponJpaEntity toEntity(Coupon coupon) {
        return new CouponJpaEntity(
            coupon.code().value(),
            coupon.createdAt(),
            coupon.maxUses().value(),
            coupon.currentUses().value(),
            coupon.country().isoCode());
    }

    public CouponRedemption toDomain(CouponRedemptionJpaEntity entity) {
        return CouponRedemption.record(
            CouponCode.of(entity.getCouponCode()),
            UserId.of(entity.getUserId()),
            entity.getRedeemedAt());
    }

    public CouponRedemptionJpaEntity toEntity(CouponRedemption redemption) {
        return new CouponRedemptionJpaEntity(
            redemption.couponCode().value(),
            redemption.userId().value(),
            redemption.redeemedAt());
    }
}
