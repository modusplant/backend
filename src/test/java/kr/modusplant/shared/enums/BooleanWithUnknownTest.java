package kr.modusplant.shared.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BooleanWithUnknownTest {
    @Test
    @DisplayName("true로 TRUE 반환")
    void testFromNullableBoolean_givenTrue_willReturnTrue() {
        // given & when
        BooleanWithUnknown result = BooleanWithUnknown.fromNullableBoolean(true);

        // then
        assertThat(result).isEqualTo(BooleanWithUnknown.TRUE);
        assertThat(result.getValue()).isEqualTo("true");
    }

    @Test
    @DisplayName("false로 FALSE 반환")
    void testFromNullableBoolean_givenFalse_willReturnFalse() {
        // given & when
        BooleanWithUnknown result = BooleanWithUnknown.fromNullableBoolean(false);

        // then
        assertThat(result).isEqualTo(BooleanWithUnknown.FALSE);
        assertThat(result.getValue()).isEqualTo("false");
    }

    @Test
    @DisplayName("null로 UNKNOWN 반환")
    void testFromNullableBoolean_givenNull_willReturnUnknown() {
        // given & when
        BooleanWithUnknown result = BooleanWithUnknown.fromNullableBoolean(null);

        // then
        assertThat(result).isEqualTo(BooleanWithUnknown.UNKNOWN);
        assertThat(result.getValue()).isEqualTo("unknown");
    }
}
