package kr.modusplant.infrastructure.prohibitedword.model;

import kr.modusplant.infrastructure.normalization.enums.TextNormalizationType;

public record ProhibitedWordMatch(ProhibitedWord prohibitedWord, String keyword, TextNormalizationType textNormalizationType, int originalStart, int originalEnd) {
}
