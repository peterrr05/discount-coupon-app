package core.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IpAddressTest {

    @ParameterizedTest
    @ValueSource(strings = {"127.0.0.1", "0.0.0.0", "255.255.255.255", "8.8.8.8"})
    void givenValidIpv4WhenOfThenReturnsInstance(String raw) {
        // when
        IpAddress ip = IpAddress.of(raw);

        // then
        assertThat(ip.value()).isEqualTo(raw);
    }

    @ParameterizedTest
    @ValueSource(strings = {"::1", "2001:db8::1", "fe80::1"})
    void givenValidIpv6WhenOfThenReturnsInstance(String raw) {
        // when
        IpAddress ip = IpAddress.of(raw);

        // then
        assertThat(ip.value()).isEqualTo(raw);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  "})
    void givenBlankInputWhenOfThenThrowsIllegalArgumentException(String raw) {
        // when / then
        assertThatThrownBy(() -> IpAddress.of(raw))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"999.999.999.999", "abc.def.ghi.jkl", "127.0.0", "1234"})
    void givenInvalidFormatWhenOfThenThrowsIllegalArgumentException(String raw) {
        // when / then
        assertThatThrownBy(() -> IpAddress.of(raw))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void givenSameValueWhenEqualsThenReturnsTrue() {
        // when
        IpAddress first = IpAddress.of("127.0.0.1");
        IpAddress second = IpAddress.of("127.0.0.1");

        // then
        assertThat(first).isEqualTo(second);
        assertThat(first.hashCode()).isEqualTo(second.hashCode());
        assertThat(first.toString()).isEqualTo("127.0.0.1");
        assertThat(first).isNotEqualTo(IpAddress.of("127.0.0.2"));
        assertThat(first).isNotEqualTo("127.0.0.1");
        assertThat(first).isNotEqualTo(null);
    }
}
