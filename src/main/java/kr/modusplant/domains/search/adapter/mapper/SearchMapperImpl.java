package kr.modusplant.domains.search.adapter.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import kr.modusplant.domains.search.usecase.model.read.SearchPostReadModel;
import kr.modusplant.domains.search.usecase.port.mapper.SearchMapper;
import kr.modusplant.domains.search.usecase.response.SearchPostResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static kr.modusplant.shared.constant.DisplayNickname.WITHDRAWN_MEMBER_DISPLAY_NICKNAME;

@Component
@RequiredArgsConstructor
public class SearchMapperImpl implements SearchMapper {
    @Override
    public SearchPostResponse toSearchPostResponse(
            SearchPostReadModel readModel, JsonNode content) {
        return new SearchPostResponse(
                readModel.ulid(),
                readModel.primaryCategory(),
                readModel.secondaryCategory(),
                readModel.isWithdrawn() ? WITHDRAWN_MEMBER_DISPLAY_NICKNAME : readModel.nickname(),
                readModel.isWithdrawn(),
                readModel.title(),
                content,
                readModel.likeCount(),
                readModel.publishedAt(),
                readModel.commentCount(),
                readModel.isLiked(),
                readModel.isBookmarked(),
                readModel.importance(),
                readModel.maxWordSimilarity()
        );
    }
}
