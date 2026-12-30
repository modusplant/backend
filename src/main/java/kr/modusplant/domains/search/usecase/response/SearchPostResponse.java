package kr.modusplant.domains.search.usecase.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record SearchPostResponse(
        @Schema(description = "게시글의 식별자", example = "01JXEDF9SNSMAVBY8Z3P5YXK5J")
        @JsonProperty("postId")
        String ulid,

        @Schema(description = "게시글이 속한 1차 항목", example = "팁")
        String primaryCategory,

        @Schema(description = "게시글이 속한 2차 항목", example = "물꽂이 + 잎꽂이")
        String secondaryCategory,

        @Schema(description = "게시글을 작성한 회원의 닉네임(탈퇴한 회원이면 `탈퇴한 사용자`)", example = "제트드랍")
        String nickname,

        @Schema(description = "게시글을 작성한 회원의 탈퇴 여부", example = "false")
        boolean isWithdrawn,

        @Schema(description = "게시글의 제목", example = "이거 과습인가요?")
        String title,

        @Schema(description = "게시글 컨텐츠 미리보기")
        JsonNode content,

        @Schema(description = "게시글 좋아요 수")
        Integer likeCount,

        @Schema(description = "게시글이 게시된 날짜 및 시간")
        LocalDateTime publishedAt,

        @Schema(description = "게시글의 댓글수")
        Integer commentCount,

        @Schema(description = "게시글 좋아요 여부")
        Boolean isLiked,

        @Schema(description = "게시글 북마크 여부")
        Boolean isBookmarked,

        @Schema(description = "게시글 중요도")
        Integer importance,

        @Schema(description = "게시글 최대 정확도")
        Double maxWordSimilarity
) {
}
