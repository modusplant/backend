package kr.modusplant.infrastructure.prohibitedword.model;

import java.time.LocalDateTime;
import java.util.List;

public record ProhibitedWordDetectionResult(List<List<ProhibitedWordMatch>> matches, int score, boolean isReportable, LocalDateTime detectedAt) {
}
