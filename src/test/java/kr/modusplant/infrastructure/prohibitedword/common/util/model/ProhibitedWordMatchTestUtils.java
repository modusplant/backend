package kr.modusplant.infrastructure.prohibitedword.common.util.model;

import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordMatch;

import static kr.modusplant.infrastructure.normalization.enums.TextNormalizationType.LIGHT;

public interface ProhibitedWordMatchTestUtils extends ProhibitedWordTestUtils {
    ProhibitedWordMatch testProhibitedWordMatch = new ProhibitedWordMatch(testProhibitedWord, "시발", LIGHT, 0, 2);
}
