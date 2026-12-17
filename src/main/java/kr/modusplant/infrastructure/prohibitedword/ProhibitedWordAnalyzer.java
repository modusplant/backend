package kr.modusplant.infrastructure.prohibitedword;

import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordAnalysisResult;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordMatch;
import kr.modusplant.infrastructure.prohibitedword.property.ProhibitedWordAutoAbuseReportProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ProhibitedWordAnalyzer {
    private final ProhibitedWordAutoAbuseReportProperties prohibitedWordAutoAbuseReportProperties;

    public ProhibitedWordAnalysisResult analyze(List<List<ProhibitedWordMatch>> prohibitedWordMatchesPerText) {
        Map<AnalyzedOccurrence, Integer> occurrenceSeverityMap = new LinkedHashMap<>();
        for (int textIndex = 0; textIndex < prohibitedWordMatchesPerText.size(); textIndex++) {
            for (ProhibitedWordMatch match : prohibitedWordMatchesPerText.get(textIndex)) {
                occurrenceSeverityMap.merge(
                        new AnalyzedOccurrence(textIndex, match.keyword(), match.originalStart(), match.originalEnd()),
                        match.prohibitedWord().severity(), Math::max);
            }
        }
        int scoreLimit = prohibitedWordAutoAbuseReportProperties.scoreLimit();
        int score = 0;
        for (int severity : occurrenceSeverityMap.values()) {
            if (score >= scoreLimit) {
                break;
            }
            score += severity;
        }
        if (score > scoreLimit) {
            score = scoreLimit;
        }
        List<List<ProhibitedWordMatch>> copiedMatches = prohibitedWordMatchesPerText.stream().map(List::copyOf).toList();
        return new ProhibitedWordAnalysisResult(copiedMatches, score,
                score >= prohibitedWordAutoAbuseReportProperties.threshold(), LocalDateTime.now());
    }

    private record AnalyzedOccurrence(int textIndex, String keyword, int originalStart, int originalEnd) {
    }
}
