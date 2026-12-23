package kr.modusplant.domains.member.usecase.model.read;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.LocalDateTime;

public record PostAbuseReportDashboardReadModel(
        String ulid,
        String title,
        JsonNode content,
        Boolean isPublished,
        Integer reportCount,
        String status,
        String statusValue,
        LocalDateTime firstReportedAt,
        LocalDateTime lastReportedAt,
        Boolean isAutoDetected,
        LocalDateTime autoDetectedAt,
        LocalDateTime displayTimestamp,
        String nickname,
        String isWithdrawn) {
}