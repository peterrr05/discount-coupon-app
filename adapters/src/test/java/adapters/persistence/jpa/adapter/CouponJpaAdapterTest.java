package adapters.persistence.jpa.adapter;

import adapters.persistence.jpa.AbstractJpaIntegrationTest;
import adapters.persistence.jpa.PersistenceTestBootConfig;
import adapters.persistence.jpa.repository.CouponJpaRepository;
import core.model.Coupon;
import core.model.CouponCode;
import core.model.Country;
import core.model.MaxUses;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(classes = PersistenceTestBootConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CouponJpaAdapterTest extends AbstractJpaIntegrationTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-05-11T10:15:30Z");

    @Autowired
    private CouponJpaAdapter adapter;

    @Autowired
    private CouponJpaRepository repository;

    @Test
    void givenSavedCouponWhenFindByCodeThenReturnsCoupon() {
        // given
        adapter.save(freshCoupon("WIOSNA", 10));

        // when
        Optional<Coupon> found = adapter.findByCode(CouponCode.of("WIOSNA"));

        // then
        assertThat(found).isPresent();
        assertThat(found.get().code().value()).isEqualTo("WIOSNA");
        assertThat(found.get().maxUses().value()).isEqualTo(10);
        assertThat(found.get().country().isoCode()).isEqualTo("PL");
    }

    @Test
    void givenMissingCodeWhenFindByCodeThenReturnsEmptyOptional() {
        // when
        Optional<Coupon> found = adapter.findByCode(CouponCode.of("ABSENT"));

        // then
        assertThat(found).isEmpty();
    }

    @Test
    void givenCouponBelowMaxWhenIncrementUsesAtomicallyThenReturnsTrueAndIncrements() {
        // given
        adapter.save(freshCoupon("LATO", 5));

        // when
        boolean wasIncremented = adapter.incrementUsesAtomically(CouponCode.of("LATO"));

        // then
        assertThat(wasIncremented).isTrue();
        Coupon reloaded = adapter.findByCode(CouponCode.of("LATO")).orElseThrow();
        assertThat(reloaded.currentUses().value()).isEqualTo(1);
    }

    @Test
    void givenCouponAtMaxWhenIncrementUsesAtomicallyThenReturnsFalseAndKeepsCounter() {
        // given
        adapter.save(freshCoupon("CAP", 1));
        adapter.incrementUsesAtomically(CouponCode.of("CAP"));

        // when
        boolean wasIncremented = adapter.incrementUsesAtomically(CouponCode.of("CAP"));

        // then
        assertThat(wasIncremented).isFalse();
        Coupon reloaded = adapter.findByCode(CouponCode.of("CAP")).orElseThrow();
        assertThat(reloaded.currentUses().value()).isEqualTo(1);
    }

    @Test
    void givenMultipleCouponsWhenSaveBatchThenAllPersisted() {
        // given
        adapter.save(freshCoupon("AAA", 1));
        adapter.save(freshCoupon("BBB", 2));

        // when
        long count = repository.count();

        // then
        assertThat(count).isEqualTo(2);
    }

    private Coupon freshCoupon(String code, int maxUses) {
        return Coupon.create(
            CouponCode.of(code),
            Country.of("PL"),
            MaxUses.of(maxUses),
            FIXED_INSTANT);
    }
}
