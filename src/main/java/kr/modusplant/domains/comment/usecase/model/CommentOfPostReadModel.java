package kr.modusplant.domains.comment.usecase.model;

import kr.modusplant.domains.comment.domain.enums.CommentDeletionType;

import java.time.LocalDateTime;

public record CommentOfPostReadModel(
        String profileImage,
        String nickname,
        boolean isWithdrawn,
        String path,
        String content,
        int likeCount,
        boolean isLiked,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        boolean isDeleted,
        CommentDeletionType deletionType,
        boolean isChosen,
        String replyToPath,
        boolean replyToIsExisted,
        String replyToNickname,
        boolean replyToIsDeleted,
        CommentDeletionType replyToDeletionType,
        boolean replyToIsWithdrawn
) {
}
