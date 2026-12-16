package kr.modusplant.infrastructure.prohibitedword;

import kr.modusplant.infrastructure.prohibitedword.property.ProhibitedWordAutoAbuseReportProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ProhibitedWordAutoAbuseReportPropertiesTest {
    @Test
    @DisplayName("임계값 이상 점수 상한으로 참 반환")
    void testIsScoreLimitEqualOrAboveThreshold_givenScoreLimitAtThreshold_willReturnTrue() {
        // given & when
        boolean result = new ProhibitedWordAutoAbuseReportProperties(true, 3, 3).isScoreLimitEqualOrAboveThreshold();

        // then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("임계값 미만 점수 상한으로 거짓 반환")
    void testIsScoreLimitEqualOrAboveThreshold_givenScoreLimitBelowThreshold_willReturnFalse() {
        // given & when
        boolean result = new ProhibitedWordAutoAbuseReportProperties(true, 3, 2).isScoreLimitEqualOrAboveThreshold();

        // then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("null 값으로 참 반환")
    void testIsScoreLimitEqualOrAboveThreshold_givenNullValues_willReturnTrue() {
        // given & when
        boolean result = new ProhibitedWordAutoAbuseReportProperties(true, null, null).isScoreLimitEqualOrAboveThreshold();

        // then
        assertThat(result).isTrue();
    }
}
