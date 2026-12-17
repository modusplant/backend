package kr.modusplant.infrastructure.prohibitedword.common.util.model;

import kr.modusplant.infrastructure.prohibitedword.enums.ProhibitedWordScript;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWord;
import kr.modusplant.shared.enums.ProhibitedWordType;

public interface ProhibitedWordTestUtils {
    ProhibitedWord testProhibitedWord = new ProhibitedWord("시발", ProhibitedWordType.GENERAL, 2, ProhibitedWordScript.HANGUL);
    ProhibitedWord testLeadingConsonantProhibitedWord = new ProhibitedWord("ㅅㅂ", ProhibitedWordType.GENERAL, 2, ProhibitedWordScript.HANGUL);
    ProhibitedWord testEnglishProhibitedWord = new ProhibitedWord("dick", ProhibitedWordType.GENERAL, 2, ProhibitedWordScript.LATIN);
    ProhibitedWord testMildProhibitedWord = new ProhibitedWord("바보", ProhibitedWordType.GENERAL, 1, ProhibitedWordScript.HANGUL);
}
