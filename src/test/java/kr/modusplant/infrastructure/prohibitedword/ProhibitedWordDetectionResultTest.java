package kr.modusplant.infrastructure.prohibitedword;

import kr.modusplant.infrastructure.prohibitedword.property.ProhibitedWordAutoAbuseReportProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.List;

import static kr.modusplant.infrastructure.normalization.TextNormalizationType.LIGHT;
import static kr.modusplant.infrastructure.prohibitedword.common.util.ProhibitedWordTestUtils.testMildProhibitedWord;
import static kr.modusplant.infrastructure.prohibitedword.common.util.ProhibitedWordTestUtils.testProhibitedWord;
import static org.assertj.core.api.Assertions.assertThat;

class ProhibitedWordDetectionResultTest {
    private final ProhibitedWordAutoAbuseReportProperties properties = new ProhibitedWordAutoAbuseReportProperties(true, 3, 5);

    @Test
    @DisplayName("임계값 미만 점수로 ProhibitedWordDetectionResult 반환")
    void testOf_givenScoreBelowThreshold_willReturnProhibitedWordDetectionResult() {
        // given
        List<ProhibitedWordMatch> matches = List.of(new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2));

        // when
        ProhibitedWordDetectionResult result = ProhibitedWordDetectionResult.of(List.of(matches), properties);

        // then
        assertThat(result.getScore()).isEqualTo(2);
        assertThat(result.isReportable()).isFalse();
        assertThat(result.isDisabled()).isFalse();
        assertThat(result.getMatches()).isEqualTo(List.of(matches));
    }

    @Test
    @DisplayName("임계값 이상 점수로 ProhibitedWordDetectionResult 반환")
    void testOf_givenScoreAtThreshold_willReturnProhibitedWordDetectionResult() {
        // given
        List<ProhibitedWordMatch> matches = List.of(
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2),
                new ProhibitedWordMatch(testMildProhibitedWord, "바보", LIGHT, 3, 5));

        // when
        ProhibitedWordDetectionResult result = ProhibitedWordDetectionResult.of(List.of(matches), properties);

        // then
        assertThat(result.getScore()).isEqualTo(3);
        assertThat(result.isReportable()).isTrue();
    }

    @Test
    @DisplayName("같은 위치의 중복 일치로 ProhibitedWordDetectionResult 반환")
    void testOf_givenDuplicateOccurrences_willReturnProhibitedWordDetectionResult() {
        // given
        List<ProhibitedWordMatch> matches = List.of(
                new ProhibitedWordMatch(testMildProhibitedWord, "시발", LIGHT, 0, 2),
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2),
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2));

        // when
        ProhibitedWordDetectionResult result = ProhibitedWordDetectionResult.of(List.of(matches), properties);

        // then
        assertThat(result.getScore()).isEqualTo(2);
        assertThat(result.isReportable()).isFalse();
    }

    @Test
    @DisplayName("점수 상한 초과로 ProhibitedWordDetectionResult 반환")
    void testOf_givenScoreAboveLimit_willReturnProhibitedWordDetectionResult() {
        // given
        List<ProhibitedWordMatch> matches = List.of(
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2),
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 3, 5),
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 6, 8),
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 9, 11));

        // when
        ProhibitedWordDetectionResult result = ProhibitedWordDetectionResult.of(List.of(matches), properties);

        // then
        assertThat(result.getScore()).isEqualTo(5);
        assertThat(result.isReportable()).isTrue();
    }

    @Test
    @DisplayName("일치 없음으로 ProhibitedWordDetectionResult 반환")
    void testOf_givenNoMatches_willReturnProhibitedWordDetectionResult() {
        // given & when
        ProhibitedWordDetectionResult result = ProhibitedWordDetectionResult.of(List.of(), properties);

        // then
        assertThat(result.getScore()).isZero();
        assertThat(result.isReportable()).isFalse();
    }

    @Test
    @DisplayName("고정된 현재 시각으로 ProhibitedWordDetectionResult 반환")
    void testOf_givenFixedCurrentTime_willReturnProhibitedWordDetectionResult() {
        // given
        LocalDateTime currentTime = LocalDateTime.of(2026, 4, 30, 6, 0);

        // when
        ProhibitedWordDetectionResult result;
        try (MockedStatic<LocalDateTime> mockedTime = Mockito.mockStatic(LocalDateTime.class)) {
            mockedTime.when(LocalDateTime::now).thenReturn(currentTime);
            result = ProhibitedWordDetectionResult.of(List.of(), properties);
        }

        // then
        assertThat(result.getDetectedAt()).isEqualTo(currentTime);
    }

    @Test
    @DisplayName("다른 텍스트의 같은 위치 일치로 ProhibitedWordDetectionResult 반환")
    void testOf_givenSameOccurrenceInDifferentTexts_willReturnProhibitedWordDetectionResult() {
        // given
        List<ProhibitedWordMatch> matches = List.of(new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2));

        // when
        ProhibitedWordDetectionResult result = ProhibitedWordDetectionResult.of(List.of(matches, matches), properties);

        // then
        assertThat(result.getScore()).isEqualTo(4);
        assertThat(result.isReportable()).isTrue();
        assertThat(result.getMatches()).isEqualTo(List.of(matches, matches));
    }
}
