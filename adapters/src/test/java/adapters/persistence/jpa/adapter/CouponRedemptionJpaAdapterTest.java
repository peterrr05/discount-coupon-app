package adapters.persistence.jpa.adapter;

import adapters.persistence.jpa.AbstractJpaIntegrationTest;
import adapters.persistence.jpa.PersistenceTestBootConfig;
import adapters.persistence.jpa.repository.CouponJpaRepository;
import adapters.persistence.jpa.repository.CouponRedemptionJpaRepository;
import core.model.CouponCode;
import core.model.CouponRedemption;
import core.model.Country;
import core.model.MaxUses;
import core.model.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import usecases.spi.DuplicateRedemptionException;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(classes = PersistenceTestBootConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CouponRedemptionJpaAdapterTest extends AbstractJpaIntegrationTest {

    private static final String CODE = "WIOSNA";
    private static final String USER = "user-42";
    private static final Instant FIXED_INSTANT = Instant.parse("2026-05-11T10:15:30Z");

    @Autowired
    private CouponRedemptionJpaAdapter redemptionAdapter;

    @Autowired
    private CouponJpaAdapter couponAdapter;

    @Autowired
    private CouponRedemptionJpaRepository redemptionRepository;

    @Autowired
    private CouponJpaRepository couponRepository;

    @BeforeEach
    void setUp() {
        redemptionRepository.deleteAllInBatch();
        couponRepository.deleteAllInBatch();
        couponAdapter.save(core.model.Coupon.create(
            CouponCode.of(CODE),
            Country.of("PL"),
            MaxUses.of(10),
            FIXED_INSTANT));
    }

    @Test
    void givenExistingRedemptionWhenExistsByCodeAndUserIdThenReturnsTrue() {
        // given
        redemptionAdapter.save(CouponRedemption.record(
            CouponCode.of(CODE), UserId.of(USER), FIXED_INSTANT));

        // when
        boolean exists = redemptionAdapter.existsByCodeAndUserId(
            CouponCode.of(CODE), UserId.of(USER));

        // then
        assertThat(exists).isTrue();
    }

    @Test
    void givenNoRedemptionWhenExistsByCodeAndUserIdThenReturnsFalse() {
        // when
        boolean exists = redemptionAdapter.existsByCodeAndUserId(
            CouponCode.of(CODE), UserId.of("nobody"));

        // then
        assertThat(exists).isFalse();
    }

    @Test
    void givenSecondInsertSameUserAndCodeWhenSaveThenThrowsDuplicateRedemptionException() {
        // given
        redemptionAdapter.save(CouponRedemption.record(
            CouponCode.of(CODE), UserId.of(USER), FIXED_INSTANT));

        // when / then
        assertThatThrownBy(() -> redemptionAdapter.save(CouponRedemption.record(
            CouponCode.of(CODE), UserId.of(USER), FIXED_INSTANT)))
            .isInstanceOf(DuplicateRedemptionException.class);
    }
}
