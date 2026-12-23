package kr.modusplant.domains.comment.usecase.model;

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
        boolean isChosen,
        String replyToPath,
        boolean replyToIsExisted,
        String replyToNickname,
        boolean replyToIsDeleted,
        boolean replyToIsWithdrawn
) {
}
