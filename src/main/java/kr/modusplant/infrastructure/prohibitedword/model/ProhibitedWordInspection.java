package kr.modusplant.infrastructure.prohibitedword.model;

import java.util.List;

public record ProhibitedWordInspection(String maskedText, List<ProhibitedWordMatch> matches) {
}
