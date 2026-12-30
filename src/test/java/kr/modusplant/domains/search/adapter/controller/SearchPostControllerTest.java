package kr.modusplant.domains.search.adapter.controller;

import java.util.List;
import kr.modusplant.domains.search.adapter.mapper.SearchMapperImpl;
import kr.modusplant.domains.search.adapter.translator.SearchPostTranslator;
import kr.modusplant.domains.search.domain.enums.SearchPostSortCondition;
import kr.modusplant.domains.search.domain.enums.SearchPostTarget;
import kr.modusplant.domains.search.domain.exception.enums.SearchErrorCode;
import kr.modusplant.domains.search.domain.vo.SearchPostImportance;
import kr.modusplant.domains.search.usecase.port.mapper.SearchMapper;
import kr.modusplant.domains.search.usecase.port.repository.SearchPostConditionRepository;
import kr.modusplant.domains.search.usecase.port.repository.SearchPostHistoryRepository;
import kr.modusplant.domains.search.usecase.port.repository.SearchPostRepository;
import kr.modusplant.domains.search.usecase.record.SearchPostRecord;
import kr.modusplant.domains.search.usecase.response.SearchPostRelevanceSortedPageResponse;
import kr.modusplant.domains.search.usecase.response.SearchPostResponse;
import kr.modusplant.shared.exception.EmptyValueException;
import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import kr.modusplant.shared.library.jpa.exception.enums.EntityErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.*;
import static kr.modusplant.domains.post.common.constant.PostJsonNodeConstant.TEST_POST_CONTENT;
import static kr.modusplant.domains.post.common.constant.PostJsonNodeConstant.TEST_POST_CONTENT_THUMBNAIL_KEY;
import static kr.modusplant.domains.post.common.constant.PrimaryCategoryConstant.TEST_COMM_PRIMARY_CATEGORY_ID;
import static kr.modusplant.domains.post.common.constant.SecondaryCategoryConstant.TEST_COMM_SECONDARY_CATEGORIES_ID;
import static kr.modusplant.domains.search.common.constant.SearchDoubleConstant.TEST_SEARCH_KEYWORD_SIMILARITY_1;
import static kr.modusplant.domains.search.common.constant.SearchIntegerConstant.TEST_SEARCH_POST_SIZE;
import static kr.modusplant.domains.search.common.constant.SearchStringConstant.TEST_SEARCH_KEYWORD;
import static kr.modusplant.domains.search.common.util.domain.vo.SearchKeywordSimilarityTestUtils.testSearchKeywordSimilarity1;
import static kr.modusplant.domains.search.common.util.domain.vo.SearchKeywordTestUtils.testSearchKeyword;
import static kr.modusplant.domains.search.common.util.domain.vo.SearchPostIdTestUtils.testSearchPostId;
import static kr.modusplant.domains.search.common.util.domain.vo.SearchPostImportanceTestUtils.testSearchPostImportanceTitle;
import static kr.modusplant.domains.search.common.util.domain.vo.SearchPostPublishedAtTestUtils.testSearchPostPublishedAt;
import static kr.modusplant.domains.search.common.util.domain.vo.SearchResultListSizeTestUtils.testSearchResultListSize;
import static kr.modusplant.domains.search.common.util.domain.vo.SearcherIdTestUtils.testSearcherId;
import static kr.modusplant.domains.search.common.util.domain.vo.nullobject.EmptySearcherIdTestUtils.testEmptySearcherId;
import static kr.modusplant.domains.search.common.util.usecase.model.read.SearchPostReadModelTestUtils.testSearchPostReadModelList;
import static kr.modusplant.domains.search.common.util.usecase.record.SearchPostRecordTestUtils.testSearchPostRecordRelevance;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willDoNothing;
import static org.mockito.Mockito.verify;

class SearchPostControllerTest {
    private final SearchPostTranslator searchPostTranslator = Mockito.mock(SearchPostTranslator.class);
    private final SearchPostRepository searchPostRepository = Mockito.mock(SearchPostRepository.class);
    private final SearchPostConditionRepository searchPostConditionRepository = Mockito.mock(SearchPostConditionRepository.class);
    private final SearchPostHistoryRepository searchPostHistoryRepository = Mockito.mock(SearchPostHistoryRepository.class);
    private final SearchMapper searchMapper = new SearchMapperImpl();
    private final SearchPostController searchPostController = new SearchPostController(searchPostTranslator, searchMapper, searchPostRepository, searchPostConditionRepository, searchPostHistoryRepository);

    @Test
    @DisplayName("키워드로 발행된 게시글을 최신순으로 조회")
    void testSearchByKeywordWithLatest_givenKeywordAndCursor_willReturnCursorPageResponse() {
        // given
        given(searchPostConditionRepository.isIdExist(any())).willReturn(true);
        given(searchPostConditionRepository.isIdsExist(any(), any())).willReturn(true);
        given(searchPostRepository.searchByKeywordWithRelevance(
                testSearchKeyword, SearchPostTarget.TITLE_CONTENT_COMMENT,
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORIES_ID,
                testSearchPostId, testSearchPostPublishedAt, testSearchPostImportanceTitle,
                testSearchKeywordSimilarity1, testSearchResultListSize, testSearcherId))
                .willReturn(testSearchPostReadModelList);
        given(searchPostTranslator.getJsonNodeContentPreview(TEST_POST_CONTENT, TEST_POST_CONTENT_THUMBNAIL_KEY)).willReturn(TEST_POST_CONTENT_JSON_NODE);
        willDoNothing().given(searchPostHistoryRepository).saveSearchKeyword(testSearchKeyword, testSearcherId);

        // when
        SearchPostRelevanceSortedPageResponse<SearchPostResponse> result =
                searchPostController.searchByKeyword(testSearchPostRecordRelevance);

        // then
        assertThat(result).isNotNull();
        assertThat(result.posts()).hasSize(1);
        assertThat(result.posts().getFirst().ulid()).isEqualTo(TEST_POST_ULID);
        assertThat(result.nextUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(result.hasNext()).isTrue();

        verify(searchPostRepository).searchByKeywordWithRelevance(
                testSearchKeyword, SearchPostTarget.TITLE_CONTENT_COMMENT,
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORIES_ID,
                testSearchPostId, testSearchPostPublishedAt, testSearchPostImportanceTitle,
                testSearchKeywordSimilarity1, testSearchResultListSize, testSearcherId);
        verify(searchPostTranslator).getJsonNodeContentPreview(TEST_POST_CONTENT, TEST_POST_CONTENT_THUMBNAIL_KEY);
    }

    @Test
    @DisplayName("1차 항목이 null이고 2차 항목이 존재하는 조건으로 searchByKeyword 호출 시 예외 발생")
    void testSearchByKeyword_withNullPrimaryAndNotEmptySecondary_willThrowException() {
        // given
        // primaryCategoryId를 null로 설정
        SearchPostRecord record = new SearchPostRecord(
                TEST_SEARCH_KEYWORD, SearchPostTarget.TITLE_CONTENT_COMMENT, SearchPostSortCondition.RELEVANCE,
                null, TEST_COMM_SECONDARY_CATEGORIES_ID,
                TEST_POST_ULID, TEST_POST_PUBLISHED_AT,
                SearchPostImportance.title().getValue(), TEST_SEARCH_KEYWORD_SIMILARITY_1,
                TEST_SEARCH_POST_SIZE, MEMBER_BASIC_USER_UUID);
        given(searchPostConditionRepository.isIdExist(any())).willReturn(true);

        // when
        InvalidValueException exception = assertThrows(InvalidValueException.class, () ->
                searchPostController.searchByKeyword(record));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(SearchErrorCode.INCORRECT_SEARCH_POST_CATEGORY_ID);
    }

    @Test
    @DisplayName("존재하지 않는 1차 항목 ID로 searchByKeyword 호출 시 예외 발생")
    void testSearchByKeyword_withInvalidPrimaryId_willThrowException() {
        // given
        SearchPostRecord record = new SearchPostRecord(
                TEST_SEARCH_KEYWORD, SearchPostTarget.TITLE_CONTENT_COMMENT, SearchPostSortCondition.RELEVANCE,
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORIES_ID,
                TEST_POST_ULID, TEST_POST_PUBLISHED_AT,
                SearchPostImportance.title().getValue(), TEST_SEARCH_KEYWORD_SIMILARITY_1, TEST_SEARCH_POST_SIZE, MEMBER_BASIC_USER_UUID);
        given(searchPostConditionRepository.isIdExist(record.primaryCategoryId())).willReturn(false);

        // when
        NotFoundEntityException exception = assertThrows(NotFoundEntityException.class, () ->
                searchPostController.searchByKeyword(record));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(EntityErrorCode.NOT_FOUND_PRIMARY_CATEGORY);
    }

    @Test
    @DisplayName("1차 항목과 매칭되지 않는 2차 항목 ID들로 searchByKeyword 호출 시 예외 발생")
    void testSearchByKeyword_withInvalidSecondaryIds_willThrowException() {
        // given
        SearchPostRecord record = new SearchPostRecord(
                TEST_SEARCH_KEYWORD, SearchPostTarget.TITLE_CONTENT_COMMENT, SearchPostSortCondition.RELEVANCE,
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORIES_ID,
                TEST_POST_ULID, TEST_POST_PUBLISHED_AT,
                SearchPostImportance.title().getValue(), TEST_SEARCH_KEYWORD_SIMILARITY_1,
                TEST_SEARCH_POST_SIZE, MEMBER_BASIC_USER_UUID);
        given(searchPostConditionRepository.isIdExist(any())).willReturn(true);

        given(searchPostConditionRepository.isIdExist(record.primaryCategoryId())).willReturn(true);
        given(searchPostConditionRepository.isIdsExist(record.primaryCategoryId(), record.secondaryCategoryIds())).willReturn(false);

        // when
        InvalidValueException exception = assertThrows(InvalidValueException.class, () ->
                searchPostController.searchByKeyword(record));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(SearchErrorCode.INCORRECT_SEARCH_POST_CATEGORY_ID);
    }

    @Test
    @DisplayName("size가 null인 레코드로 searchByKeyword 호출 시 예외 발생")
    void testSearchByKeyword_givenNullSize_willThrowException() {
        // given
        SearchPostRecord record = new SearchPostRecord(
                TEST_SEARCH_KEYWORD, SearchPostTarget.TITLE_CONTENT_COMMENT, SearchPostSortCondition.RELEVANCE,
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORIES_ID,
                TEST_POST_ULID, TEST_POST_PUBLISHED_AT,
                SearchPostImportance.title().getValue(), TEST_SEARCH_KEYWORD_SIMILARITY_1,
                null, MEMBER_BASIC_USER_UUID);
        given(searchPostConditionRepository.isIdExist(any())).willReturn(true);
        given(searchPostConditionRepository.isIdsExist(any(), any())).willReturn(true);

        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                searchPostController.searchByKeyword(record));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(SearchErrorCode.EMPTY_SEARCH_RESULT_LIST_SIZE);
    }

    @Test
    @DisplayName("허용 범위를 벗어난 size로 searchByKeyword 호출 시 예외 발생")
    void testSearchByKeyword_givenSizeOutOfRange_willThrowException() {
        // given
        SearchPostRecord record = new SearchPostRecord(
                TEST_SEARCH_KEYWORD, SearchPostTarget.TITLE_CONTENT_COMMENT, SearchPostSortCondition.RELEVANCE,
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORIES_ID,
                TEST_POST_ULID, TEST_POST_PUBLISHED_AT,
                SearchPostImportance.title().getValue(), TEST_SEARCH_KEYWORD_SIMILARITY_1,
                51, MEMBER_BASIC_USER_UUID);
        given(searchPostConditionRepository.isIdExist(any())).willReturn(true);
        given(searchPostConditionRepository.isIdsExist(any(), any())).willReturn(true);

        // when
        InvalidValueException exception = assertThrows(InvalidValueException.class, () ->
                searchPostController.searchByKeyword(record));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(SearchErrorCode.SEARCH_RESULT_LIST_SIZE_OUT_OF_RANGE);
    }

    @Test
    @DisplayName("회원 ID가 없는 익명 사용자로 searchByKeyword 호출 시 정상 응답 반환")
    void testSearchByKeyword_givenNullMemberId_willReturnResponseForAnonymousUser() {
        // given
        SearchPostRecord record = new SearchPostRecord(
                TEST_SEARCH_KEYWORD, SearchPostTarget.TITLE_CONTENT_COMMENT, SearchPostSortCondition.RELEVANCE,
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORIES_ID,
                TEST_POST_ULID, TEST_POST_PUBLISHED_AT,
                SearchPostImportance.title().getValue(), TEST_SEARCH_KEYWORD_SIMILARITY_1,
                TEST_SEARCH_POST_SIZE, null);
        given(searchPostConditionRepository.isIdExist(any())).willReturn(true);
        given(searchPostConditionRepository.isIdsExist(any(), any())).willReturn(true);
        given(searchPostRepository.searchByKeywordWithRelevance(
                testSearchKeyword, SearchPostTarget.TITLE_CONTENT_COMMENT,
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORIES_ID,
                testSearchPostId, testSearchPostPublishedAt, testSearchPostImportanceTitle,
                testSearchKeywordSimilarity1, testSearchResultListSize, testEmptySearcherId))
                .willReturn(testSearchPostReadModelList);
        given(searchPostTranslator.getJsonNodeContentPreview(TEST_POST_CONTENT, TEST_POST_CONTENT_THUMBNAIL_KEY)).willReturn(TEST_POST_CONTENT_JSON_NODE);

        // when
        SearchPostRelevanceSortedPageResponse<SearchPostResponse> result =
                searchPostController.searchByKeyword(record);

        // then
        assertThat(result).isNotNull();
        verify(searchPostRepository).searchByKeywordWithRelevance(
                testSearchKeyword, SearchPostTarget.TITLE_CONTENT_COMMENT,
                TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORIES_ID,
                testSearchPostId, testSearchPostPublishedAt, testSearchPostImportanceTitle,
                testSearchKeywordSimilarity1, testSearchResultListSize, testEmptySearcherId);
        verify(searchPostHistoryRepository).saveSearchKeyword(testSearchKeyword, testEmptySearcherId);
    }

    @Test
    @DisplayName("회원의 검색 기록을 문자열 목록으로 반환")
    void testGetSearchHistory_givenMemberIdAndSize_willReturnList() {
        // given
        given(searchPostHistoryRepository.getSearchHistory(testSearcherId, TEST_SEARCH_POST_SIZE))
                .willReturn(List.of(testSearchKeyword));

        // when
        List<String> result = searchPostController.getSearchHistory(MEMBER_BASIC_USER_UUID, TEST_SEARCH_POST_SIZE);

        // then
        assertThat(result).containsExactly(testSearchKeyword.getValue());
    }

    @Test
    @DisplayName("검색 키워드 삭제 수행")
    void testDeleteSearchKeyword_givenKeywordAndMemberId_willProcessDelete() {
        // when
        searchPostController.deleteSearchKeyword(TEST_SEARCH_KEYWORD, MEMBER_BASIC_USER_UUID);

        // then
        verify(searchPostHistoryRepository).removeSearchKeyword(testSearchKeyword, testSearcherId);
    }

    @Test
    @DisplayName("검색 기록 전체 삭제 수행")
    void testDeleteAllSearchHistory_givenMemberId_willProcessDelete() {
        // when
        searchPostController.deleteAllSearchHistory(MEMBER_BASIC_USER_UUID);

        // then
        verify(searchPostHistoryRepository).removeAllSearchHistory(testSearcherId);
    }
}