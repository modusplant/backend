package kr.modusplant.infrastructure.prohibitedword;

import kr.modusplant.infrastructure.normalization.TextNormalizationType;
import kr.modusplant.shared.kernel.inspector.ProhibitedWordInspector;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ProhibitedWordHolder implements ProhibitedWordInspector {
    private final ProhibitedWordEngine prohibitedWordEngine;
    private final ProhibitedWordAutoAbuseReportProperties prohibitedWordAutoAbuseReportProperties;

    @Override
    public boolean containsProhibitedWord(String text) {
        return !prohibitedWordEngine.match(text).isEmpty();
    }

    public String maskProhibitedWord(String text) {
        if (StringUtils.isBlank(text)) {
            return text;
        }
        return mask(text, prohibitedWordEngine.match(text));
    }

    public ProhibitedWordInspection inspectProhibitedWord(String text) {
        if (StringUtils.isBlank(text)) {
            return new ProhibitedWordInspection(text, List.of());
        }
        List<ProhibitedWordMatch> prohibitedWordMatches = prohibitedWordEngine.match(text);
        return new ProhibitedWordInspection(mask(text, prohibitedWordMatches), prohibitedWordMatches);
    }

    public ProhibitedWordDetectionResult detectProhibitedWord(List<ProhibitedWordMatch> prohibitedWordMatches) {
        if (!prohibitedWordAutoAbuseReportProperties.enabled()) {
            return ProhibitedWordDetectionResult.DISABLED;
        }
        return ProhibitedWordDetectionResult.of(prohibitedWordMatches, prohibitedWordAutoAbuseReportProperties);
    }

    private static String mask(String text, List<ProhibitedWordMatch> prohibitedWordMatches) {
        boolean[] maskedCodeUnits = new boolean[text.length()];
        for (ProhibitedWordMatch prohibitedWordMatch : prohibitedWordMatches) {
            if (prohibitedWordMatch.textNormalizationType() == TextNormalizationType.LINE_INITIAL) {
                continue;
            }
            Arrays.fill(maskedCodeUnits, prohibitedWordMatch.originalStart(), prohibitedWordMatch.originalEnd(), true);
        }
        StringBuilder maskedText = new StringBuilder(text.length());
        for (int codeUnitIndex = 0; codeUnitIndex < text.length(); codeUnitIndex++) {
            if (!maskedCodeUnits[codeUnitIndex]) {
                maskedText.append(text.charAt(codeUnitIndex));
            } else if (codeUnitIndex == 0 || !maskedCodeUnits[codeUnitIndex - 1]) {
                maskedText.append("***");
            }
        }
        return maskedText.toString();
    }
}
