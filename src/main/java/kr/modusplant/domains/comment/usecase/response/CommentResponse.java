package kr.modusplant.domains.comment.usecase.response;

public record CommentResponse(
        String postId,
        String path,
        String nickname,
        boolean isWithdrawn,
        String content,
        boolean isDeleted,
        String createdAt
) {
}
