package kr.modusplant.infrastructure.prohibitedword;

import java.util.List;

public record ProhibitedWordInspection(String maskedText, List<ProhibitedWordMatch> matches) {
}
