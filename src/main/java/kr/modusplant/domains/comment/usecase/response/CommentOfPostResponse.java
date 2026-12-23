package kr.modusplant.domains.comment.usecase.response;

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
        boolean isChosen,
        String replyToPath,
        boolean replyToIsExisted,
        String replyToNickname,
        boolean replyToIsDeleted,
        boolean replyToIsWithdrawn
) {
}
