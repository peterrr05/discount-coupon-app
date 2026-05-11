package core.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserIdTest {

    @Test
    void givenValidValueWhenOfThenStoresTrimmedValue() {
        // when
        UserId userId = UserId.of("  user-42 ");

        // then
        assertThat(userId.value()).isEqualTo("user-42");
        assertThat(userId.toString()).isEqualTo("user-42");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t"})
    void givenBlankInputWhenOfThenThrowsIllegalArgumentException(String input) {
        // when / then
        assertThatThrownBy(() -> UserId.of(input))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void givenTooLongInputWhenOfThenThrowsIllegalArgumentException() {
        // given
        String tooLong = "u".repeat(129);

        // when / then
        assertThatThrownBy(() -> UserId.of(tooLong))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void givenSameValueWhenEqualsThenReturnsTrue() {
        // when
        UserId first = UserId.of("user-1");
        UserId second = UserId.of("user-1");

        // then
        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
        assertThat(first).isNotEqualTo(UserId.of("user-2"));
        assertThat(first).isNotEqualTo("user-1");
        assertThat(first).isNotEqualTo(null);
    }
}
