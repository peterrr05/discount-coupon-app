package adapters.persistence.jpa.repository;

import adapters.persistence.jpa.entity.CouponRedemptionJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CouponRedemptionJpaRepository extends JpaRepository<CouponRedemptionJpaEntity, Long> {

    boolean existsByCouponCodeAndUserId(String couponCode, String userId);

    long countByCouponCode(String couponCode);
}
