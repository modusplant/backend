package kr.modusplant.infrastructure.prohibitedword.model;

import java.util.List;

public record ProhibitedWordInspectionAndMaskingResult(String maskedText, List<ProhibitedWordMatch> matches) {
    public static final char MASK_CHARACTER = '*';

    public boolean isMaskCharacterPresent() {
        return maskedText != null && maskedText.indexOf(MASK_CHARACTER) >= 0;
    }
}
