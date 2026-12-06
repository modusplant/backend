package kr.modusplant.infrastructure.prohibitedword;

import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
public final class ProhibitedWordDetectionResult {
    public static final ProhibitedWordDetectionResult DISABLED = new ProhibitedWordDetectionResult(List.of(), 0, false, true);

    private final List<ProhibitedWordMatch> matches;
    private final int score;
    private final boolean isReportable;
    private final boolean isDisabled;

    private ProhibitedWordDetectionResult(List<ProhibitedWordMatch> matches, int score, boolean isReportable, boolean isDisabled) {
        this.matches = matches;
        this.score = score;
        this.isReportable = isReportable;
        this.isDisabled = isDisabled;
    }

    public static ProhibitedWordDetectionResult of(List<ProhibitedWordMatch> matches,
                                             ProhibitedWordAutoReportProperties properties) {
        Map<MatchedOccurrence, Integer> occurrenceSeverityMap = new LinkedHashMap<>();
        for (ProhibitedWordMatch match : matches) {
            occurrenceSeverityMap.merge(
                    new MatchedOccurrence(match.keyword(), match.originalStart(), match.originalEnd()),
                    match.prohibitedWord().severity(), Math::max);
        }
        int score = 0;
        for (int severity : occurrenceSeverityMap.values()) {
            if (score >= properties.scoreLimit()) {
                break;
            }
            score += severity;
        }
        if (score > properties.scoreLimit()) {
            score = properties.scoreLimit();
        }
        return new ProhibitedWordDetectionResult(List.copyOf(matches), score, score >= properties.threshold(), false);
    }

    private record MatchedOccurrence(String keyword, int originalStart, int originalEnd) {
    }
}
