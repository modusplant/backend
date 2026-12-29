package kr.modusplant.domains.search.framework.outbound;

import kr.modusplant.domains.search.common.util.usecase.model.read.SearchPostReadModelTestUtils;
import kr.modusplant.domains.search.domain.enums.SearchPostTarget;
import kr.modusplant.domains.search.framework.outbound.jooq.repository.SearchPostJooqRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static kr.modusplant.domains.post.common.constant.PrimaryCategoryConstant.TEST_COMM_PRIMARY_CATEGORY_ID;
import static kr.modusplant.domains.post.common.constant.SecondaryCategoryConstant.TEST_COMM_SECONDARY_CATEGORY_ID_2;
import static kr.modusplant.domains.search.common.util.domain.vo.SearchKeywordSimilarityTestUtils.testSearchKeywordSimilarity08;
import static kr.modusplant.domains.search.common.util.domain.vo.SearchKeywordTestUtils.testSearchKeyword;
import static kr.modusplant.domains.search.common.util.domain.vo.SearchPostIdTestUtils.testSearchPostId;
import static kr.modusplant.domains.search.common.util.domain.vo.SearchPostImportanceTestUtils.testSearchPostImportanceTitle;
import static kr.modusplant.domains.search.common.util.domain.vo.SearchPostPublishedAtTestUtils.testSearchPostPublishedAt;
import static kr.modusplant.domains.search.common.util.domain.vo.SearchResultListSizeTestUtils.testSearchResultListSize;
import static kr.modusplant.domains.search.common.util.domain.vo.SearcherIdTestUtils.testSearcherId;
import static kr.modusplant.domains.search.common.util.domain.vo.nullobject.EmptySearchKeywordSimilarityTestUtils.testEmptySearchKeywordSimilarity;
import static kr.modusplant.domains.search.common.util.domain.vo.nullobject.EmptySearchPostIdTestUtils.testEmptySearchPostId;
import static kr.modusplant.domains.search.common.util.domain.vo.nullobject.EmptySearchPostImportanceTestUtils.testEmptySearchPostImportance;
import static kr.modusplant.domains.search.common.util.domain.vo.nullobject.EmptySearchPostPublishedAtTestUtils.testEmptySearchPostPublishedAt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

class SearchPostRepositoryAdapterTest implements SearchPostReadModelTestUtils {
    private final SearchPostJooqRepository searchPostJooqRepository = Mockito.mock(SearchPostJooqRepository.class);
    private final SearchPostRepositoryAdapter searchPostRepositoryAdapter =
            new SearchPostRepositoryAdapter(searchPostJooqRepository);

    @Test
    @DisplayName("키워드로 최신순 List 반환")
    void testSearchByKeywordWithLatest_givenKeyword_willReturnList() {
        // given
        given(searchPostJooqRepository.searchByKeywordWithLatest(
                testSearchKeyword.getValue(), SearchPostTarget.TITLE,
                TEST_COMM_PRIMARY_CATEGORY_ID, List.of(TEST_COMM_SECONDARY_CATEGORY_ID_2),
                testSearchPostId.getValue(), testSearchPostPublishedAt.getValue(),
                testSearchResultListSize.getValue(), testSearcherId.getValue()))
                .willReturn(testSearchPostReadModelList);

        // when & then
        assertThat(searchPostRepositoryAdapter.searchByKeywordWithLatest(
                testSearchKeyword, SearchPostTarget.TITLE,
                TEST_COMM_PRIMARY_CATEGORY_ID, List.of(TEST_COMM_SECONDARY_CATEGORY_ID_2),
                testSearchPostId, testSearchPostPublishedAt, testSearchResultListSize, testSearcherId))
                .isEqualTo(testSearchPostReadModelList);
    }

    @Test
    @DisplayName("키워드로 관련도순 List 반환")
    void testSearchByKeywordWithRelevance_givenKeyword_willReturnList() {
        // given
        given(searchPostJooqRepository.searchByKeywordWithRelevance(
                testSearchKeyword.getValue(), SearchPostTarget.TITLE,
                TEST_COMM_PRIMARY_CATEGORY_ID, List.of(TEST_COMM_SECONDARY_CATEGORY_ID_2),
                testSearchPostId.getValue(), testSearchPostPublishedAt.getValue(),
                testSearchPostImportanceTitle.getValue(), testSearchKeywordSimilarity08.getValue(),
                testSearchResultListSize.getValue(), testSearcherId.getValue()))
                .willReturn(testSearchPostReadModelList);

        // when & then
        assertThat(searchPostRepositoryAdapter.searchByKeywordWithRelevance(
                testSearchKeyword, SearchPostTarget.TITLE,
                TEST_COMM_PRIMARY_CATEGORY_ID, List.of(TEST_COMM_SECONDARY_CATEGORY_ID_2),
                testSearchPostId, testSearchPostPublishedAt, testSearchPostImportanceTitle, testSearchKeywordSimilarity08,
                testSearchResultListSize, testSearcherId))
                .isEqualTo(testSearchPostReadModelList);
    }

    @Test
    @DisplayName("빈 커서로 관련도순 List 반환")
    void testSearchByKeywordWithRelevance_givenEmptyCursor_willReturnList() {
        // given
        given(searchPostJooqRepository.searchByKeywordWithRelevance(
                testSearchKeyword.getValue(), SearchPostTarget.TITLE,
                TEST_COMM_PRIMARY_CATEGORY_ID, List.of(TEST_COMM_SECONDARY_CATEGORY_ID_2),
                null, null, null, null,
                testSearchResultListSize.getValue(), testSearcherId.getValue()))
                .willReturn(testSearchPostReadModelList);

        // when & then
        assertThat(searchPostRepositoryAdapter.searchByKeywordWithRelevance(
                testSearchKeyword, SearchPostTarget.TITLE,
                TEST_COMM_PRIMARY_CATEGORY_ID, List.of(TEST_COMM_SECONDARY_CATEGORY_ID_2),
                testEmptySearchPostId, testEmptySearchPostPublishedAt,
                testEmptySearchPostImportance, testEmptySearchKeywordSimilarity,
                testSearchResultListSize, testSearcherId))
                .isEqualTo(testSearchPostReadModelList);
    }
}
