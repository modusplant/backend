package kr.modusplant.infrastructure.prohibitedword;

import lombok.Getter;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
public final class ProhibitedWordDetectionResult {
    public static final ProhibitedWordDetectionResult DISABLED = new ProhibitedWordDetectionResult(List.of(), 0, false, true, null);

    private final List<ProhibitedWordMatch> matches;
    private final int score;
    private final boolean isReportable;
    private final boolean isDisabled;
    private final LocalDateTime detectedAt;

    private ProhibitedWordDetectionResult(List<ProhibitedWordMatch> matches, int score, boolean isReportable, boolean isDisabled, LocalDateTime detectedAt) {
        this.matches = matches;
        this.score = score;
        this.isReportable = isReportable;
        this.isDisabled = isDisabled;
        this.detectedAt = detectedAt;
    }

    public static ProhibitedWordDetectionResult of(List<ProhibitedWordMatch> matches,
                                             ProhibitedWordAutoAbuseReportProperties properties) {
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
        return new ProhibitedWordDetectionResult(List.copyOf(matches), score, score >= properties.threshold(), false, LocalDateTime.now());
    }

    private record MatchedOccurrence(String keyword, int originalStart, int originalEnd) {
    }
}
