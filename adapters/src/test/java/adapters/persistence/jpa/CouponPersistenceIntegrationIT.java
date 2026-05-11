package adapters.persistence.jpa;

import adapters.persistence.jpa.adapter.CouponJpaAdapter;
import adapters.persistence.jpa.adapter.CouponRedemptionJpaAdapter;
import adapters.persistence.jpa.entity.CouponJpaEntity;
import adapters.persistence.jpa.entity.CouponRedemptionJpaEntity;
import adapters.persistence.jpa.repository.CouponJpaRepository;
import adapters.persistence.jpa.repository.CouponRedemptionJpaRepository;
import core.model.Coupon;
import core.model.CouponCode;
import core.model.CouponRedemption;
import core.model.Country;
import core.model.MaxUses;
import core.model.UserId;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.annotation.DirtiesContext;
import usecases.spi.DuplicateRedemptionException;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = PersistenceTestBootConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CouponPersistenceIntegrationIT extends AbstractJpaIntegrationTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-05-11T10:15:30Z");
    private static final String CODE_WIOSNA = "WIOSNA";
    private static final String CODE_LATO = "LATO";
    private static final int DEFAULT_MAX_USES = 5;

    @Autowired
    private CouponJpaAdapter couponAdapter;

    @Autowired
    private CouponRedemptionJpaAdapter redemptionAdapter;

    @Autowired
    private CouponJpaRepository couponRepository;

    @Autowired
    private CouponRedemptionJpaRepository redemptionRepository;

    @PersistenceContext
    private EntityManager entityManager;

    @Test
    void givenFlywayMigratedSchemaWhenPersistCouponThenAllColumnsRoundTripped() {
        // given
        Coupon original = freshCoupon(CODE_WIOSNA, DEFAULT_MAX_USES);

        // when
        couponAdapter.save(original);
        Coupon reloaded = couponAdapter.findByCode(CouponCode.of(CODE_WIOSNA)).orElseThrow();

        // then
        assertThat(reloaded.code().value()).isEqualTo(CODE_WIOSNA);
        assertThat(reloaded.country().isoCode()).isEqualTo("PL");
        assertThat(reloaded.maxUses().value()).isEqualTo(DEFAULT_MAX_USES);
        assertThat(reloaded.currentUses().value()).isZero();
        assertThat(reloaded.createdAt()).isEqualTo(FIXED_INSTANT);
    }

    @Test
    void givenLowercaseInputWhenLoadingViaDomainCodeThenNormalizesAndFindsExistingRow() {
        // given
        couponAdapter.save(freshCoupon(CODE_WIOSNA, DEFAULT_MAX_USES));

        // when
        boolean foundByLowercase = couponAdapter.findByCode(CouponCode.of("wiosna")).isPresent();
        boolean foundByMixedCase = couponAdapter.findByCode(CouponCode.of("WiOsNa")).isPresent();

        // then
        assertThat(foundByLowercase).isTrue();
        assertThat(foundByMixedCase).isTrue();
        assertThat(couponRepository.count()).isEqualTo(1);
    }

    @Test
    void givenExistingCodeWhenSavingAnotherEntityWithSameCodeThenViolatesUniqueConstraint() {
        // given
        couponRepository.saveAndFlush(rawEntity(CODE_WIOSNA, DEFAULT_MAX_USES));

        // when / then
        assertThatThrownBy(() -> couponRepository.saveAndFlush(rawEntity(CODE_WIOSNA, DEFAULT_MAX_USES)))
            .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void givenCouponWithRedemptionsWhenCouponDeletedThenCascadeRemovesRedemptions() {
        // given
        couponAdapter.save(freshCoupon(CODE_WIOSNA, DEFAULT_MAX_USES));
        redemptionAdapter.save(redemption(CODE_WIOSNA, "user-a"));
        redemptionAdapter.save(redemption(CODE_WIOSNA, "user-b"));

        // when
        couponRepository.deleteAll();
        couponRepository.flush();

        // then
        assertThat(redemptionRepository.countByCouponCode(CODE_WIOSNA)).isZero();
        assertThat(redemptionRepository.count()).isZero();
    }

    @Test
    void givenMultipleCouponsAndRedemptionsWhenCountByCouponCodeThenScopesPerCoupon() {
        // given
        couponAdapter.save(freshCoupon(CODE_WIOSNA, DEFAULT_MAX_USES));
        couponAdapter.save(freshCoupon(CODE_LATO, DEFAULT_MAX_USES));
        redemptionAdapter.save(redemption(CODE_WIOSNA, "user-a"));
        redemptionAdapter.save(redemption(CODE_WIOSNA, "user-b"));
        redemptionAdapter.save(redemption(CODE_LATO, "user-a"));

        // when
        long wiosnaCount = redemptionRepository.countByCouponCode(CODE_WIOSNA);
        long latoCount = redemptionRepository.countByCouponCode(CODE_LATO);

        // then
        assertThat(wiosnaCount).isEqualTo(2);
        assertThat(latoCount).isEqualTo(1);
    }

    @Test
    void givenSameCouponAndUserWhenInsertingDuplicateRedemptionThenAdapterThrowsDuplicateRedemption() {
        // given
        couponAdapter.save(freshCoupon(CODE_WIOSNA, DEFAULT_MAX_USES));
        redemptionAdapter.save(redemption(CODE_WIOSNA, "user-a"));

        // when / then
        assertThatThrownBy(() -> redemptionAdapter.save(redemption(CODE_WIOSNA, "user-a")))
            .isInstanceOf(DuplicateRedemptionException.class);
    }

    @Test
    void givenCouponAtMaxUsesWhenAtomicIncrementThenReturnsFalseAndDatabaseRowStaysAtMax() {
        // given
        couponAdapter.save(freshCoupon(CODE_WIOSNA, 2));
        assertThat(couponAdapter.incrementUsesAtomically(CouponCode.of(CODE_WIOSNA))).isTrue();
        assertThat(couponAdapter.incrementUsesAtomically(CouponCode.of(CODE_WIOSNA))).isTrue();

        // when
        boolean wasIncremented = couponAdapter.incrementUsesAtomically(CouponCode.of(CODE_WIOSNA));

        // then
        assertThat(wasIncremented).isFalse();
        assertThat(currentUsesViaFreshRead(CODE_WIOSNA)).isEqualTo(2);
    }

    private int currentUsesViaFreshRead(String code) {
        entityManager.flush();
        entityManager.clear();
        return couponRepository.findByCode(code).orElseThrow().getCurrentUses();
    }

    @Test
    void givenSavedCouponsWhenFindAllThenReturnsCouponsInPersistedState() {
        // given
        couponAdapter.save(freshCoupon(CODE_WIOSNA, DEFAULT_MAX_USES));
        couponAdapter.save(freshCoupon(CODE_LATO, DEFAULT_MAX_USES));

        // when
        List<CouponJpaEntity> all = couponRepository.findAll();

        // then
        assertThat(all)
            .extracting(CouponJpaEntity::getCode)
            .containsExactlyInAnyOrder(CODE_WIOSNA, CODE_LATO);
        assertThat(all)
            .extracting(CouponJpaEntity::getCountry)
            .allMatch("PL"::equals);
    }

    @Test
    void givenPersistedRedemptionWhenQueriedViaJpaThenExposesAllAuditFields() {
        // given
        couponAdapter.save(freshCoupon(CODE_WIOSNA, DEFAULT_MAX_USES));
        redemptionAdapter.save(redemption(CODE_WIOSNA, "user-a"));

        // when
        CouponRedemptionJpaEntity persisted = redemptionRepository.findAll().get(0);

        // then
        assertThat(persisted.getCouponCode()).isEqualTo(CODE_WIOSNA);
        assertThat(persisted.getUserId()).isEqualTo("user-a");
        assertThat(persisted.getRedeemedAt()).isEqualTo(FIXED_INSTANT);
        assertThat(persisted.getId()).isNotNull();
    }

    private Coupon freshCoupon(String code, int maxUses) {
        return Coupon.create(
            CouponCode.of(code),
            Country.of("PL"),
            MaxUses.of(maxUses),
            FIXED_INSTANT);
    }

    private CouponRedemption redemption(String code, String userId) {
        return CouponRedemption.record(
            CouponCode.of(code),
            UserId.of(userId),
            FIXED_INSTANT);
    }

    private CouponJpaEntity rawEntity(String code, int maxUses) {
        return new CouponJpaEntity(code, FIXED_INSTANT, maxUses, 0, "PL");
    }
}
