package kr.modusplant.infrastructure.prohibitedword.model;

import kr.modusplant.infrastructure.prohibitedword.enums.ProhibitedWordScript;
import kr.modusplant.shared.enums.ProhibitedWordType;

public record ProhibitedWord(String word, ProhibitedWordType type, int severity, ProhibitedWordScript script) {
}
