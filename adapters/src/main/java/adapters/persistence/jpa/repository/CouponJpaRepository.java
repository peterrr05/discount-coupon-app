package adapters.persistence.jpa.repository;

import adapters.persistence.jpa.entity.CouponJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CouponJpaRepository extends JpaRepository<CouponJpaEntity, Long> {

    Optional<CouponJpaEntity> findByCode(String code);

    @Modifying
    @Query("update CouponJpaEntity c "
        + "set c.currentUses = c.currentUses + 1 "
        + "where c.code = :code and c.currentUses < c.maxUses")
    int incrementUsesAtomically(@Param("code") String code);
}
