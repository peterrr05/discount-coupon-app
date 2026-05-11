package adapters.web.mapper;

import adapters.web.dto.CreateCouponResponse;
import adapters.web.dto.RedeemCouponResponse;
import core.model.Coupon;
import core.model.CouponCode;
import core.model.Country;
import core.model.MaxUses;
import org.junit.jupiter.api.Test;
import usecases.api.RedeemCouponResult;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class CouponWebMapperTest {

    private static final Instant FIXED_INSTANT = Instant.parse("2026-05-11T10:15:30Z");

    private final CouponWebMapper mapper = new CouponWebMapper();

    @Test
    void givenDomainCouponWhenToCreateResponseThenMapsAllFields() {
        // given
        Coupon coupon = Coupon.create(
            CouponCode.of("WIOSNA"),
            Country.of("PL"),
            MaxUses.of(50),
            FIXED_INSTANT);

        // when
        CreateCouponResponse response = mapper.toCreateResponse(coupon);

        // then
        assertThat(response.code()).isEqualTo("WIOSNA");
        assertThat(response.country()).isEqualTo("PL");
        assertThat(response.maxUses()).isEqualTo(50);
        assertThat(response.currentUses()).isZero();
        assertThat(response.createdAt()).isEqualTo(FIXED_INSTANT);
    }

    @Test
    void givenRedeemResultWhenToRedeemResponseThenMapsAllFields() {
        // given
        RedeemCouponResult result = new RedeemCouponResult("WIOSNA", "user-42", FIXED_INSTANT);

        // when
        RedeemCouponResponse response = mapper.toRedeemResponse(result);

        // then
        assertThat(response.couponCode()).isEqualTo("WIOSNA");
        assertThat(response.userId()).isEqualTo("user-42");
        assertThat(response.redeemedAt()).isEqualTo(FIXED_INSTANT);
    }
}
