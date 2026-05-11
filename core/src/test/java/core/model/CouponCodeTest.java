package core.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CouponCodeTest {

    @Test
    void givenLowercaseInputWhenOfThenNormalizesToUppercase() {
        // when
        CouponCode code = CouponCode.of("wiosna");

        // then
        assertThat(code.value()).isEqualTo("WIOSNA");
    }

    @Test
    void givenSurroundingWhitespaceWhenOfThenTrimsAndNormalizes() {
        // when
        CouponCode code = CouponCode.of("  promo-1  ");

        // then
        assertThat(code.value()).isEqualTo("PROMO-1");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t"})
    void givenBlankInputWhenOfThenThrowsIllegalArgumentException(String input) {
        // when / then
        assertThatThrownBy(() -> CouponCode.of(input))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("blank");
    }

    @ParameterizedTest
    @ValueSource(strings = {"$$$", "abc def", "kupon!", "with space"})
    void givenInvalidCharactersWhenOfThenThrowsIllegalArgumentException(String input) {
        // when / then
        assertThatThrownBy(() -> CouponCode.of(input))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void givenTooLongInputWhenOfThenThrowsIllegalArgumentException() {
        // given
        String tooLong = "A".repeat(65);

        // when / then
        assertThatThrownBy(() -> CouponCode.of(tooLong))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("length");
    }

    @Test
    void givenSameNormalizedValueWhenEqualsThenReturnsTrue() {
        // when
        CouponCode first = CouponCode.of("wiosna");
        CouponCode second = CouponCode.of("WIOSNA");

        // then
        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
    }

    @Test
    void givenDifferentValuesWhenEqualsThenReturnsFalse() {
        // when
        CouponCode first = CouponCode.of("WIOSNA");
        CouponCode second = CouponCode.of("LATO");

        // then
        assertThat(first).isNotEqualTo(second);
        assertThat(first).isNotEqualTo("WIOSNA");
        assertThat(first).isNotEqualTo(null);
    }

    @Test
    void givenCouponCodeWhenToStringThenReturnsNormalizedValue() {
        // when
        CouponCode code = CouponCode.of("promo");

        // then
        assertThat(code.toString()).isEqualTo("PROMO");
    }
}
