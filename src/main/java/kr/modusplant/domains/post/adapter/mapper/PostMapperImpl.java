package kr.modusplant.domains.post.adapter.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import kr.modusplant.domains.post.usecase.port.mapper.PostMapper;
import kr.modusplant.domains.post.usecase.record.DraftPostReadModel;
import kr.modusplant.domains.post.usecase.record.PostDetailDataReadModel;
import kr.modusplant.domains.post.usecase.record.PostDetailReadModel;
import kr.modusplant.domains.post.usecase.record.PostSummaryReadModel;
import kr.modusplant.domains.post.usecase.response.DraftPostResponse;
import kr.modusplant.domains.post.usecase.response.PostDetailDataResponse;
import kr.modusplant.domains.post.usecase.response.PostDetailResponse;
import kr.modusplant.domains.post.usecase.response.PostSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static kr.modusplant.shared.constant.DisplayNickname.WITHDRAWN_MEMBER_DISPLAY_NICKNAME;

@Component
@RequiredArgsConstructor
public class PostMapperImpl implements PostMapper {

    @Override
    public PostDetailResponse toPostDetailResponse(PostDetailReadModel postDetailReadModel, String profileImageUrl, JsonNode content, Long viewCount) {
        return new PostDetailResponse(
                postDetailReadModel.ulid(),
                postDetailReadModel.primaryCategoryId(),
                postDetailReadModel.primaryCategory(),
                postDetailReadModel.secondaryCategoryId(),
                postDetailReadModel.secondaryCategory(),
                postDetailReadModel.isWithdrawn() ? null : postDetailReadModel.authorUuid(),
                postDetailReadModel.isWithdrawn() ? WITHDRAWN_MEMBER_DISPLAY_NICKNAME : postDetailReadModel.nickname(),
                postDetailReadModel.isWithdrawn(),
                postDetailReadModel.isWithdrawn() ? null : profileImageUrl,
                postDetailReadModel.likeCount(),
                viewCount==null ? 0 : viewCount,
                postDetailReadModel.title(),
                content,
                postDetailReadModel.isPublished(),
                postDetailReadModel.publishedAt(),
                postDetailReadModel.editedAt(),
                postDetailReadModel.isLiked(),
                postDetailReadModel.isBookmarked()
        );
    }

    @Override
    public PostDetailDataResponse toPostDetailDataResponse(PostDetailDataReadModel postDetailDataReadModel, JsonNode content, String thumbnailFilename) {
        return new PostDetailDataResponse(
                postDetailDataReadModel.ulid(),
                postDetailDataReadModel.primaryCategoryId(),
                postDetailDataReadModel.primaryCategory(),
                postDetailDataReadModel.secondaryCategoryId(),
                postDetailDataReadModel.secondaryCategory(),
                postDetailDataReadModel.isWithdrawn() ? null : postDetailDataReadModel.authorUuid(),
                postDetailDataReadModel.isWithdrawn() ? WITHDRAWN_MEMBER_DISPLAY_NICKNAME : postDetailDataReadModel.nickname(),
                postDetailDataReadModel.isWithdrawn(),
                postDetailDataReadModel.title(),
                content,
                thumbnailFilename,
                postDetailDataReadModel.isPublished(),
                postDetailDataReadModel.publishedAt(),
                postDetailDataReadModel.editedAt()
        );
    }

    @Override
    public PostSummaryResponse toPostSummaryResponse(PostSummaryReadModel postSummaryReadModel, JsonNode content) {
        return new PostSummaryResponse(
                postSummaryReadModel.ulid(),
                postSummaryReadModel.primaryCategory(),
                postSummaryReadModel.secondaryCategory(),
                postSummaryReadModel.isWithdrawn() ? WITHDRAWN_MEMBER_DISPLAY_NICKNAME : postSummaryReadModel.nickname(),
                postSummaryReadModel.isWithdrawn(),
                postSummaryReadModel.title(),
                content,
                postSummaryReadModel.likeCount(),
                postSummaryReadModel.publishedAt(),
                postSummaryReadModel.commentCount(),
                postSummaryReadModel.isLiked(),
                postSummaryReadModel.isBookmarked()
        );
    }

    @Override
    public DraftPostResponse toDraftPostResponse(DraftPostReadModel draftPostReadModel, JsonNode content) {
        return new DraftPostResponse(
                draftPostReadModel.ulid(),
                draftPostReadModel.primaryCategory(),
                draftPostReadModel.secondaryCategory(),
                draftPostReadModel.title(),
                content,
                draftPostReadModel.editedAt()
        );
    }
}
