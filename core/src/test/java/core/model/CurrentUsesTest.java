package core.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrentUsesTest {

    @Test
    void givenZeroFactoryWhenZeroThenReturnsZero() {
        // when
        CurrentUses uses = CurrentUses.zero();

        // then
        assertThat(uses.value()).isZero();
    }

    @Test
    void givenCurrentUsesWhenIncrementThenIncreasesByOne() {
        // given
        CurrentUses uses = CurrentUses.of(5);

        // when
        CurrentUses incremented = uses.increment();

        // then
        assertThat(incremented.value()).isEqualTo(6);
        assertThat(uses.value()).isEqualTo(5);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -100})
    void givenNegativeValueWhenOfThenThrowsIllegalArgumentException(int value) {
        // when / then
        assertThatThrownBy(() -> CurrentUses.of(value))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void givenUsesEqualMaxWhenHasReachedThenReturnsTrue() {
        // when
        boolean reached = CurrentUses.of(10).hasReached(MaxUses.of(10));

        // then
        assertThat(reached).isTrue();
    }

    @Test
    void givenUsesBelowMaxWhenHasReachedThenReturnsFalse() {
        // when
        boolean reached = CurrentUses.of(9).hasReached(MaxUses.of(10));

        // then
        assertThat(reached).isFalse();
    }

    @Test
    void givenSameValueWhenEqualsThenReturnsTrue() {
        // when
        CurrentUses first = CurrentUses.of(3);
        CurrentUses second = CurrentUses.of(3);

        // then
        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
        assertThat(first.toString()).isEqualTo("3");
        assertThat(first).isNotEqualTo(CurrentUses.of(4));
        assertThat(first).isNotEqualTo("3");
        assertThat(first).isNotEqualTo(null);
    }
}
