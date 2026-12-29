package kr.modusplant.domains.member.usecase.model.read;

import kr.modusplant.domains.comment.domain.enums.CommentDeletionType;
import kr.modusplant.domains.post.domain.enums.PostDeletionType;

import java.time.LocalDateTime;

public record CommentAbuseReportDashboardReadModel(
        String postUlid,
        String path,
        String content,
        String isPostDeleted,
        PostDeletionType postDeletionType,
        String isDeleted,
        CommentDeletionType deletionType,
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
