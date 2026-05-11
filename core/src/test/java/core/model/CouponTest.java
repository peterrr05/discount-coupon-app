package core.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CouponTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-05-11T10:15:30Z");
    private static final CouponCode CODE = CouponCode.of("WIOSNA");
    private static final Country POLAND = Country.of("PL");
    private static final Country GERMANY = Country.of("DE");

    @Test
    void givenCreateInputsWhenCreateThenCurrentUsesIsZeroAndCreatedAtIsCaptured() {
        // when
        Coupon coupon = Coupon.create(CODE, POLAND, MaxUses.of(10), FIXED_INSTANT);

        // then
        assertThat(coupon.code()).isEqualTo(CODE);
        assertThat(coupon.country()).isEqualTo(POLAND);
        assertThat(coupon.maxUses().value()).isEqualTo(10);
        assertThat(coupon.currentUses().value()).isZero();
        assertThat(coupon.createdAt()).isEqualTo(FIXED_INSTANT);
        assertThat(coupon.version()).isZero();
        assertThat(coupon.isExhausted()).isFalse();
    }

    @Test
    void givenFreshCouponWhenWithIncrementedUsesThenCurrentUsesIncreases() {
        // given
        Coupon coupon = Coupon.create(CODE, POLAND, MaxUses.of(3), FIXED_INSTANT);

        // when
        Coupon incremented = coupon.withIncrementedUses();

        // then
        assertThat(incremented.currentUses().value()).isEqualTo(1);
        assertThat(coupon.currentUses().value()).isZero();
    }

    @Test
    void givenCouponAtMaxUsesWhenIncrementThenThrowsIllegalStateException() {
        // given
        Coupon exhausted = Coupon.rehydrate(
            CODE, POLAND, MaxUses.of(1), CurrentUses.of(1), FIXED_INSTANT, 0L);

        // when / then
        assertThatThrownBy(exhausted::withIncrementedUses)
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining(CODE.value());
    }

    @Test
    void givenMatchingCountryWhenIsAllowedForThenReturnsTrue() {
        // given
        Coupon coupon = Coupon.create(CODE, POLAND, MaxUses.of(1), FIXED_INSTANT);

        // when / then
        assertThat(coupon.isAllowedFor(POLAND)).isTrue();
        assertThat(coupon.isAllowedFor(GERMANY)).isFalse();
    }

    @Test
    void givenSameCodeWhenEqualsThenReturnsTrue() {
        // given
        Coupon first = Coupon.create(CODE, POLAND, MaxUses.of(1), FIXED_INSTANT);
        Coupon second = Coupon.create(CODE, GERMANY, MaxUses.of(2), FIXED_INSTANT);

        // when / then
        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
        assertThat(first).isNotEqualTo("WIOSNA");
        assertThat(first).isNotEqualTo(null);
        assertThat(first).isNotEqualTo(Coupon.create(CouponCode.of("OTHER"), POLAND, MaxUses.of(1), FIXED_INSTANT));
    }
}
