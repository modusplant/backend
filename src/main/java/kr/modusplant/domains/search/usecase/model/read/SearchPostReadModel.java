package kr.modusplant.domains.search.usecase.model.read;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.LocalDateTime;

public record SearchPostReadModel(
        String ulid,
        String primaryCategory,
        String secondaryCategory,
        String nickname,
        boolean isWithdrawn,
        String title,
        JsonNode content,
        String thumbnailPath,
        Integer likeCount,
        LocalDateTime publishedAt,
        Integer commentCount,
        Boolean isLiked,
        Boolean isBookmarked,
        Integer importance,
        Double maxWordSimilarity) {
}
