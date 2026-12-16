package kr.modusplant.infrastructure.prohibitedword.common.util.model;

import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordAnalysisResult;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordMatch;

import java.time.LocalDateTime;
import java.util.List;

import static kr.modusplant.infrastructure.normalization.enums.TextNormalizationType.LIGHT;
import static kr.modusplant.infrastructure.normalization.enums.TextNormalizationType.LINE_INITIAL;

public interface ProhibitedWordAnalysisResultTestUtils extends ProhibitedWordTestUtils {
    default ProhibitedWordAnalysisResult createReportableProhibitedWordAnalysisResult(LocalDateTime analyzedAt) {
        return new ProhibitedWordAnalysisResult(
                List.of(List.of(
                        new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2),
                        new ProhibitedWordMatch(testProhibitedWord, "시발", LINE_INITIAL, 0, 2),
                        new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 5, 7),
                        new ProhibitedWordMatch(testMildProhibitedWord, "바보", LIGHT, 3, 5))),
                5, true, analyzedAt);
    }

    default ProhibitedWordAnalysisResult createOtherReportableProhibitedWordAnalysisResult(LocalDateTime analyzedAt) {
        return new ProhibitedWordAnalysisResult(
                List.of(List.of(
                        new ProhibitedWordMatch(testEnglishProhibitedWord, "dick", LIGHT, 0, 4),
                        new ProhibitedWordMatch(testEnglishProhibitedWord, "dick", LIGHT, 5, 9))),
                4, true, analyzedAt);
    }

    default ProhibitedWordAnalysisResult createReportableProhibitedWordAnalysisResultWithSameOccurrenceInTwoTexts(LocalDateTime analyzedAt) {
        List<ProhibitedWordMatch> matches = List.of(new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2));
        return new ProhibitedWordAnalysisResult(List.of(matches, matches), 4, true, analyzedAt);
    }

    default ProhibitedWordAnalysisResult createCleanProhibitedWordAnalysisResult(LocalDateTime analyzedAt) {
        return new ProhibitedWordAnalysisResult(List.of(List.of()), 0, false, analyzedAt);
    }
}
