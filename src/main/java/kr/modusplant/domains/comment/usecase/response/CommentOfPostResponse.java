package kr.modusplant.domains.comment.usecase.response;

import kr.modusplant.domains.comment.domain.enums.CommentDeletionType;

import java.time.LocalDateTime;

public record CommentOfPostResponse(
        String profileImagePath,
        String nickname,
        boolean isWithdrawn,
        String path,
        String content,
        int likeCount,
        boolean isLiked,
        LocalDateTime createdAt,
        LocalDateTime editedAt,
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
