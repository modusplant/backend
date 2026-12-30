package kr.modusplant.domains.search.adapter.mapper;

import kr.modusplant.domains.search.common.util.usecase.model.read.SearchPostReadModelTestUtils;
import kr.modusplant.domains.search.common.util.usecase.response.SearchPostResponseTestUtils;
import kr.modusplant.domains.search.usecase.model.read.SearchPostReadModel;
import kr.modusplant.domains.search.usecase.response.SearchPostResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_CONTENT_JSON_NODE;
import static kr.modusplant.shared.constant.DisplayNickname.WITHDRAWN_MEMBER_DISPLAY_NICKNAME;
import static org.assertj.core.api.Assertions.assertThat;

class SearchMapperImplTest implements SearchPostReadModelTestUtils, SearchPostResponseTestUtils {
    private final SearchMapperImpl mapper = new SearchMapperImpl();

    @Test
    @DisplayName("읽기 모델을 응답으로 변환")
    void testToSearchPostResponse_givenReadModelAndContent_willReturnResponse() {
        // when
        SearchPostResponse result = mapper.toSearchPostResponse(testSearchPostReadModel1, TEST_POST_CONTENT_JSON_NODE);

        // then
        assertThat(result).isEqualTo(testSearchPostResponse);
    }

    @Test
    @DisplayName("탈퇴한 저자의 읽기 모델을 닉네임이 대체된 응답으로 변환")
    void testToSearchPostResponse_givenWithdrawnAuthor_willReturnResponse() {
        // given
        SearchPostReadModel readModel = new SearchPostReadModel(
                testSearchPostReadModel1.ulid(), testSearchPostReadModel1.primaryCategory(),
                testSearchPostReadModel1.secondaryCategory(), null, true, testSearchPostReadModel1.title(),
                testSearchPostReadModel1.content(), testSearchPostReadModel1.thumbnailPath(),
                testSearchPostReadModel1.likeCount(), testSearchPostReadModel1.publishedAt(),
                testSearchPostReadModel1.commentCount(), testSearchPostReadModel1.isLiked(),
                testSearchPostReadModel1.isBookmarked(), testSearchPostReadModel1.importance(),
                testSearchPostReadModel1.maxWordSimilarity());

        // when
        SearchPostResponse result = mapper.toSearchPostResponse(readModel, TEST_POST_CONTENT_JSON_NODE);

        // then
        assertThat(result.nickname()).isEqualTo(WITHDRAWN_MEMBER_DISPLAY_NICKNAME);
        assertThat(result.isWithdrawn()).isTrue();
    }
}
