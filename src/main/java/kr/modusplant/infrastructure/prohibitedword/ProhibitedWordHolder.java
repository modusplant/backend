package kr.modusplant.infrastructure.prohibitedword;

import kr.modusplant.infrastructure.normalization.enums.TextNormalizationType;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordDetectionResult;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordInspection;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordMatch;
import kr.modusplant.infrastructure.prohibitedword.property.ProhibitedWordAutoAbuseReportProperties;
import kr.modusplant.shared.kernel.inspector.ProhibitedWordInspector;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class ProhibitedWordHolder implements ProhibitedWordInspector {
    private static final int MAXIMUM_MASK_LENGTH = 3;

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

    public ProhibitedWordDetectionResult detectProhibitedWord(List<List<ProhibitedWordMatch>> prohibitedWordMatchesPerText) {
        return ProhibitedWordDetectionResult.of(prohibitedWordMatchesPerText, prohibitedWordAutoAbuseReportProperties);
    }

    private static String mask(String text, List<ProhibitedWordMatch> prohibitedWordMatches) {
        boolean[] willCodeUnitBeMasked = new boolean[text.length()];
        int[] keywordLengthSumsByOriginalStart = new int[text.length()];
        Set<MaskedOccurrence> maskedOccurrences = new HashSet<>();
        for (ProhibitedWordMatch prohibitedWordMatch : prohibitedWordMatches) {
            if (prohibitedWordMatch.textNormalizationType() == TextNormalizationType.LINE_INITIAL) {
                continue;
            }
            String keyword = prohibitedWordMatch.keyword();
            int originalStart = prohibitedWordMatch.originalStart();
            int originalEnd = prohibitedWordMatch.originalEnd();
            Arrays.fill(willCodeUnitBeMasked, originalStart, originalEnd, true);
            if (maskedOccurrences.add(new MaskedOccurrence(keyword, originalStart, originalEnd))) {
                keywordLengthSumsByOriginalStart[originalStart] += keyword.codePointCount(0, keyword.length());
            }
        }
        StringBuilder maskedText = getMaskedText(text, willCodeUnitBeMasked, keywordLengthSumsByOriginalStart);
        return maskedText.toString();
    }

    private static StringBuilder getMaskedText(String text, boolean[] willCodeUnitBeMasked, int[] keywordLengthSumsByOriginalStart) {
        StringBuilder maskedText = new StringBuilder(text.length());
        int codeUnitIndex = 0;
        while (codeUnitIndex < text.length()) {
            if (!willCodeUnitBeMasked[codeUnitIndex]) {
                maskedText.append(text.charAt(codeUnitIndex));
                codeUnitIndex++;
                continue;
            }
            int maskedSpanStart = codeUnitIndex;
            int keywordLengthSum = 0;
            while (codeUnitIndex < text.length() && willCodeUnitBeMasked[codeUnitIndex]) {
                keywordLengthSum += keywordLengthSumsByOriginalStart[codeUnitIndex];
                codeUnitIndex++;
            }
            int maskedSpanLength = text.codePointCount(maskedSpanStart, codeUnitIndex);
            maskedText.repeat('*', Math.min(MAXIMUM_MASK_LENGTH, Math.min(keywordLengthSum, maskedSpanLength)));
        }
        return maskedText;
    }

    private record MaskedOccurrence(String keyword, int originalStart, int originalEnd) {
    }
}
