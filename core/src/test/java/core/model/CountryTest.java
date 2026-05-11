package core.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CountryTest {

    @Test
    void givenLowercaseCodeWhenOfThenNormalizesToUppercase() {
        // when
        Country country = Country.of("pl");

        // then
        assertThat(country.isoCode()).isEqualTo("PL");
    }

    @Test
    void givenSurroundingWhitespaceWhenOfThenTrimsAndNormalizes() {
        // when
        Country country = Country.of("  de  ");

        // then
        assertThat(country.isoCode()).isEqualTo("DE");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "\t"})
    void givenBlankInputWhenOfThenThrowsIllegalArgumentException(String input) {
        // when / then
        assertThatThrownBy(() -> Country.of(input))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"P", "POL", "P1", "1P", "P-"})
    void givenInvalidIsoFormatWhenOfThenThrowsIllegalArgumentException(String input) {
        // when / then
        assertThatThrownBy(() -> Country.of(input))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("ISO 3166-1");
    }

    @Test
    void givenSameCodeWhenEqualsThenReturnsTrue() {
        // when
        Country first = Country.of("pl");
        Country second = Country.of("PL");

        // then
        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
        assertThat(first.toString()).isEqualTo("PL");
        assertThat(first).isNotEqualTo("PL");
        assertThat(first).isNotEqualTo(null);
    }
}
