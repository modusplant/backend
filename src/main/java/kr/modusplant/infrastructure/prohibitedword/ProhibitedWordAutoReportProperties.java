package kr.modusplant.infrastructure.prohibitedword;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.prohibited-word.auto-report")
public record ProhibitedWordAutoReportProperties(
        @NotNull Boolean enabled,
        @NotNull @Positive Integer threshold,
        @NotNull @Positive Integer scoreLimit
) {
    @AssertTrue(message = "score-limit은 threshold 이상이어야 합니다.")
    public boolean isScoreLimitEqualOrAboveThreshold() {
        return threshold == null || scoreLimit == null || scoreLimit >= threshold;
    }
}
