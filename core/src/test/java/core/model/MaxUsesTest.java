package core.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MaxUsesTest {

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -100})
    void givenNonPositiveValueWhenOfThenThrowsIllegalArgumentException(int value) {
        // when / then
        assertThatThrownBy(() -> MaxUses.of(value))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("at least");
    }

    @Test
    void givenAboveCeilingWhenOfThenThrowsIllegalArgumentException() {
        // when / then
        assertThatThrownBy(() -> MaxUses.of(MaxUses.HARD_CEILING + 1))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("must not exceed");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 10, 100, 10_000_000})
    void givenValidValueWhenOfThenReturnsInstance(int value) {
        // when
        MaxUses maxUses = MaxUses.of(value);

        // then
        assertThat(maxUses.value()).isEqualTo(value);
    }

    @Test
    void givenSameValueWhenEqualsThenReturnsTrue() {
        // when
        MaxUses first = MaxUses.of(10);
        MaxUses second = MaxUses.of(10);

        // then
        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
        assertThat(first.toString()).isEqualTo("10");
        assertThat(first).isNotEqualTo(MaxUses.of(11));
        assertThat(first).isNotEqualTo("10");
        assertThat(first).isNotEqualTo(null);
    }
}
