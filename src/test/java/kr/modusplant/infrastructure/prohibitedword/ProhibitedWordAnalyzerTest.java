package kr.modusplant.infrastructure.prohibitedword;

import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordAnalysisResult;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordMatch;
import kr.modusplant.infrastructure.prohibitedword.property.ProhibitedWordAutoAbuseReportProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.List;

import static kr.modusplant.infrastructure.normalization.enums.TextNormalizationType.LIGHT;
import static kr.modusplant.infrastructure.prohibitedword.common.util.model.ProhibitedWordTestUtils.testMildProhibitedWord;
import static kr.modusplant.infrastructure.prohibitedword.common.util.model.ProhibitedWordTestUtils.testProhibitedWord;
import static org.assertj.core.api.Assertions.assertThat;

class ProhibitedWordAnalyzerTest {
    private final ProhibitedWordAnalyzer prohibitedWordAnalyzer =
            new ProhibitedWordAnalyzer(new ProhibitedWordAutoAbuseReportProperties(true, 3, 5));

    @Test
    @DisplayName("임계값 미만 점수로 ProhibitedWordAnalysisResult 반환")
    void testAnalyze_givenScoreBelowThreshold_willReturnProhibitedWordAnalysisResult() {
        // given
        List<ProhibitedWordMatch> matches = List.of(new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2));

        // when
        ProhibitedWordAnalysisResult result = prohibitedWordAnalyzer.analyze(List.of(matches));

        // then
        assertThat(result.score()).isEqualTo(2);
        assertThat(result.isReportable()).isFalse();
        assertThat(result.matches()).isEqualTo(List.of(matches));
    }

    @Test
    @DisplayName("임계값 이상 점수로 ProhibitedWordAnalysisResult 반환")
    void testAnalyze_givenScoreAtThreshold_willReturnProhibitedWordAnalysisResult() {
        // given
        List<ProhibitedWordMatch> matches = List.of(
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2),
                new ProhibitedWordMatch(testMildProhibitedWord, "바보", LIGHT, 3, 5));

        // when
        ProhibitedWordAnalysisResult result = prohibitedWordAnalyzer.analyze(List.of(matches));

        // then
        assertThat(result.score()).isEqualTo(3);
        assertThat(result.isReportable()).isTrue();
    }

    @Test
    @DisplayName("같은 위치의 중복 일치로 ProhibitedWordAnalysisResult 반환")
    void testAnalyze_givenDuplicateOccurrences_willReturnProhibitedWordAnalysisResult() {
        // given
        List<ProhibitedWordMatch> matches = List.of(
                new ProhibitedWordMatch(testMildProhibitedWord, "시발", LIGHT, 0, 2),
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2),
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2));

        // when
        ProhibitedWordAnalysisResult result = prohibitedWordAnalyzer.analyze(List.of(matches));

        // then
        assertThat(result.score()).isEqualTo(2);
        assertThat(result.isReportable()).isFalse();
    }

    @Test
    @DisplayName("점수 상한 초과로 ProhibitedWordAnalysisResult 반환")
    void testAnalyze_givenScoreAboveLimit_willReturnProhibitedWordAnalysisResult() {
        // given
        List<ProhibitedWordMatch> matches = List.of(
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2),
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 3, 5),
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 6, 8),
                new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 9, 11));

        // when
        ProhibitedWordAnalysisResult result = prohibitedWordAnalyzer.analyze(List.of(matches));

        // then
        assertThat(result.score()).isEqualTo(5);
        assertThat(result.isReportable()).isTrue();
    }

    @Test
    @DisplayName("일치 없음으로 ProhibitedWordAnalysisResult 반환")
    void testAnalyze_givenNoMatches_willReturnProhibitedWordAnalysisResult() {
        // given & when
        ProhibitedWordAnalysisResult result = prohibitedWordAnalyzer.analyze(List.of());

        // then
        assertThat(result.score()).isZero();
        assertThat(result.isReportable()).isFalse();
    }

    @Test
    @DisplayName("고정된 현재 시각으로 ProhibitedWordAnalysisResult 반환")
    void testAnalyze_givenFixedCurrentTime_willReturnProhibitedWordAnalysisResult() {
        // given
        LocalDateTime currentTime = LocalDateTime.of(2026, 4, 30, 6, 0);

        // when
        ProhibitedWordAnalysisResult result;
        try (MockedStatic<LocalDateTime> mockedTime = Mockito.mockStatic(LocalDateTime.class)) {
            mockedTime.when(LocalDateTime::now).thenReturn(currentTime);
            result = prohibitedWordAnalyzer.analyze(List.of());
        }

        // then
        assertThat(result.analyzedAt()).isEqualTo(currentTime);
    }

    @Test
    @DisplayName("다른 텍스트의 같은 위치 일치로 ProhibitedWordAnalysisResult 반환")
    void testAnalyze_givenSameOccurrenceInDifferentTexts_willReturnProhibitedWordAnalysisResult() {
        // given
        List<ProhibitedWordMatch> matches = List.of(new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2));

        // when
        ProhibitedWordAnalysisResult result = prohibitedWordAnalyzer.analyze(List.of(matches, matches));

        // then
        assertThat(result.score()).isEqualTo(4);
        assertThat(result.isReportable()).isTrue();
        assertThat(result.matches()).isEqualTo(List.of(matches, matches));
    }
}
