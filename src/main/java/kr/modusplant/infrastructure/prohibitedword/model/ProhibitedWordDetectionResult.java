package kr.modusplant.infrastructure.prohibitedword.model;

import kr.modusplant.infrastructure.prohibitedword.property.ProhibitedWordAutoAbuseReportProperties;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
public final class ProhibitedWordDetectionResult {
    private final List<List<ProhibitedWordMatch>> matches;
    private final int score;
    private final boolean isReportable;
    private final LocalDateTime detectedAt;

    private ProhibitedWordDetectionResult(List<List<ProhibitedWordMatch>> matches, int score, boolean isReportable, LocalDateTime detectedAt) {
        this.matches = matches;
        this.score = score;
        this.isReportable = isReportable;
        this.detectedAt = detectedAt;
    }

    public static ProhibitedWordDetectionResult of(List<List<ProhibitedWordMatch>> matches,
                                             ProhibitedWordAutoAbuseReportProperties properties) {
        Map<MatchedOccurrence, Integer> occurrenceSeverityMap = new LinkedHashMap<>();
        for (int textIndex = 0; textIndex < matches.size(); textIndex++) {
            for (ProhibitedWordMatch match : matches.get(textIndex)) {
                occurrenceSeverityMap.merge(
                        new MatchedOccurrence(textIndex, match.keyword(), match.originalStart(), match.originalEnd()),
                        match.prohibitedWord().severity(), Math::max);
            }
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
        List<List<ProhibitedWordMatch>> copiedMatches = matches.stream().map(List::copyOf).toList();
        return new ProhibitedWordDetectionResult(copiedMatches, score, score >= properties.threshold(), LocalDateTime.now());
    }

    private record MatchedOccurrence(int textIndex, String keyword, int originalStart, int originalEnd) {
    }
}
