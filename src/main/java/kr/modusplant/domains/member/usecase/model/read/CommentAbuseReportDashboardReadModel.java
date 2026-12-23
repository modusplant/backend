package kr.modusplant.domains.member.usecase.model.read;

import java.time.LocalDateTime;

public record CommentAbuseReportDashboardReadModel(
        String postUlid,
        String path,
        String content,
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
