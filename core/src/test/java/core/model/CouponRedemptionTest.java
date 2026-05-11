package core.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class CouponRedemptionTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-05-11T10:15:30Z");

    @Test
    void givenFactoryInputsWhenRecordThenStoresValues() {
        // given
        CouponCode code = CouponCode.of("WIOSNA");
        UserId userId = UserId.of("user-1");

        // when
        CouponRedemption redemption = CouponRedemption.record(code, userId, FIXED_INSTANT);

        // then
        assertThat(redemption.couponCode()).isEqualTo(code);
        assertThat(redemption.userId()).isEqualTo(userId);
        assertThat(redemption.redeemedAt()).isEqualTo(FIXED_INSTANT);
    }

    @Test
    void givenSameCodeAndUserWhenEqualsThenReturnsTrue() {
        // given
        CouponRedemption first = CouponRedemption.record(
            CouponCode.of("WIOSNA"), UserId.of("user-1"), FIXED_INSTANT);
        CouponRedemption second = CouponRedemption.record(
            CouponCode.of("WIOSNA"), UserId.of("user-1"), FIXED_INSTANT.plusSeconds(60));

        // then
        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
        assertThat(first).isNotEqualTo("WIOSNA");
        assertThat(first).isNotEqualTo(null);
        assertThat(first).isNotEqualTo(CouponRedemption.record(
            CouponCode.of("OTHER"), UserId.of("user-1"), FIXED_INSTANT));
    }
}
