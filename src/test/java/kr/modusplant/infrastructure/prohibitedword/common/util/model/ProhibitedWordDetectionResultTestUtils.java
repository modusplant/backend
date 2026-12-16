package kr.modusplant.infrastructure.prohibitedword.common.util.model;

import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordDetectionResult;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordMatch;
import kr.modusplant.infrastructure.prohibitedword.property.ProhibitedWordAutoAbuseReportProperties;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.LocalDateTime;
import java.util.List;

import static kr.modusplant.infrastructure.normalization.enums.TextNormalizationType.LIGHT;
import static kr.modusplant.infrastructure.normalization.enums.TextNormalizationType.LINE_INITIAL;

public interface ProhibitedWordDetectionResultTestUtils extends ProhibitedWordTestUtils {
    default ProhibitedWordDetectionResult createReportableProhibitedWordDetectionResult(LocalDateTime detectedAt) {
        return createProhibitedWordDetectionResult(
                List.of(List.of(
                        new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2),
                        new ProhibitedWordMatch(testProhibitedWord, "시발", LINE_INITIAL, 0, 2),
                        new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 5, 7),
                        new ProhibitedWordMatch(testMildProhibitedWord, "바보", LIGHT, 3, 5))),
                detectedAt);
    }

    default ProhibitedWordDetectionResult createOtherReportableProhibitedWordDetectionResult(LocalDateTime detectedAt) {
        return createProhibitedWordDetectionResult(
                List.of(List.of(
                        new ProhibitedWordMatch(testEnglishProhibitedWord, "dick", LIGHT, 0, 4),
                        new ProhibitedWordMatch(testEnglishProhibitedWord, "dick", LIGHT, 5, 9))),
                detectedAt);
    }

    default ProhibitedWordDetectionResult createReportableProhibitedWordDetectionResultWithSameOccurrenceInTwoTexts(LocalDateTime detectedAt) {
        List<ProhibitedWordMatch> matches = List.of(new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2));
        return createProhibitedWordDetectionResult(List.of(matches, matches), detectedAt);
    }

    default ProhibitedWordDetectionResult createCleanProhibitedWordDetectionResult(LocalDateTime detectedAt) {
        return createProhibitedWordDetectionResult(List.of(List.of()), detectedAt);
    }

    private static ProhibitedWordDetectionResult createProhibitedWordDetectionResult(List<List<ProhibitedWordMatch>> matches, LocalDateTime detectedAt) {
        try (MockedStatic<LocalDateTime> mockedTime = Mockito.mockStatic(LocalDateTime.class)) {
            mockedTime.when(LocalDateTime::now).thenReturn(detectedAt);
            return ProhibitedWordDetectionResult.of(matches, new ProhibitedWordAutoAbuseReportProperties(true, 3, 30));
        }
    }
}
