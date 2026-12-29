package kr.modusplant.domains.search.framework.outbound.jooq.repository;

import kr.modusplant.domains.search.common.util.usecase.model.read.SearchPostReadModelTestUtils;
import kr.modusplant.domains.search.domain.enums.SearchPostTarget;
import kr.modusplant.domains.search.domain.vo.SearchKeyword;
import kr.modusplant.domains.search.domain.vo.SearcherId;
import kr.modusplant.domains.search.framework.outbound.jooq.mapper.supers.SearchJooqMapper;
import kr.modusplant.domains.search.usecase.model.read.SearchPostReadModel;
import kr.modusplant.shared.library.jackson.JacksonConfig;
import kr.modusplant.shared.library.jackson.ObjectMapperHolder;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.jooq.JSONB;
import org.jooq.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.sql.Timestamp;
import java.util.List;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_PUBLISHED_AT;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.domains.post.common.constant.PrimaryCategoryConstant.TEST_COMM_PRIMARY_CATEGORY_ID;
import static kr.modusplant.domains.post.common.constant.SecondaryCategoryConstant.TEST_COMM_SECONDARY_CATEGORY_ID_2;
import static kr.modusplant.domains.post.common.constant.SecondaryCategoryConstant.TEST_COMM_SECONDARY_CATEGORY_ID_3;
import static kr.modusplant.domains.search.common.constant.SearchDoubleConstant.TEST_SEARCH_KEYWORD_SIMILARITY_0_8;
import static kr.modusplant.domains.search.common.constant.SearchIntegerConstant.TEST_SEARCH_POST_SIZE;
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
import static kr.modusplant.domains.search.domain.enums.SearchPostTarget.*;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;

class SearchPostRepositoryJooqAdapterTest implements SearchPostReadModelTestUtils {
    private static final String THREE_LETTER_KEYWORD = "장미꽃";
    private static final String THREE_LETTER_PATTERN = "%장미꽃%";
    private static final String UNFILTERED_EVALUATED_HITS = "evaluated_hits as (select * from search_hits) select ";
    private static final String PUBLISHED_POST_CONDITION =
            "where (comm_post.is_published = true and comm_post.is_deleted_softly = false "
                    + "and comm_post.published_at is not null and ";

    @SuppressWarnings("unused")
    private final ObjectMapperHolder objectMapperHolder = new ObjectMapperHolder(JacksonConfig.objectMapper());

    @Test
    @DisplayName("키워드로 최신순 List 반환")
    void testSearchByKeywordWithLatest_givenKeyword_willReturnList() {
        // given
        StatementRecordingDataProvider provider =
                StatementRecordingDataProvider.create(createReadModelResult(testSearchPostReadModelList));
        SearchPostRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<SearchPostReadModel> result = searchFirstPageWithLatest(
                repository, SearchKeyword.create(THREE_LETTER_KEYWORD), TITLE_CONTENT, testSearcherId);

        // then
        assertThat(result).isEqualTo(testSearchPostReadModelList);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .contains(PUBLISHED_POST_CONDITION
                        + "(comm_post.title ilike ? escape '$' or comm_post.content_text ilike ? escape '$'))")
                .contains(UNFILTERED_EVALUATED_HITS)
                .contains("exists (select 1 as one from comm_post_like where (comm_post_like.post_ulid = e_hits.ulid "
                        + "and comm_post_like.memb_uuid = cast(? as uuid))) as isLiked")
                .contains("exists (select 1 as one from comm_post_bookmark where (comm_post_bookmark.post_ulid = e_hits.ulid "
                        + "and comm_post_bookmark.memb_uuid = cast(? as uuid))) as isBookmarked")
                .endsWith(" order by e_hits.published_at desc, e_hits.ulid desc fetch next ? rows only");
        assertThat(statement.bindings()).containsExactly(THREE_LETTER_PATTERN, THREE_LETTER_PATTERN, 0,
                MEMBER_BASIC_USER_UUID, MEMBER_BASIC_USER_UUID, null, null, TEST_SEARCH_POST_SIZE + 1L);
    }

    @Test
    @DisplayName("커서로 커서 이후의 최신순 List 반환")
    void testSearchByKeywordWithLatest_givenCursor_willReturnList() {
        // given
        StatementRecordingDataProvider provider =
                StatementRecordingDataProvider.create(createReadModelResult(List.of(testSearchPostReadModel2)));
        SearchPostRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<SearchPostReadModel> result = repository.searchByKeywordWithLatest(
                SearchKeyword.create(THREE_LETTER_KEYWORD), TITLE, null, null,
                testSearchPostId, testSearchPostPublishedAt, testSearchResultListSize, testSearcherId);

        // then
        assertThat(result).containsExactly(testSearchPostReadModel2);
        Timestamp publishedAt = Timestamp.valueOf(TEST_POST_PUBLISHED_AT);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).contains("evaluated_hits as (select * from search_hits "
                + "where (search_hits.published_at < cast(? as timestamp) "
                + "or (search_hits.published_at = cast(? as timestamp) and search_hits.ulid < ?)))");
        assertThat(statement.bindings()).startsWith(THREE_LETTER_PATTERN, publishedAt, publishedAt, TEST_POST_ULID);
    }

    @Test
    @DisplayName("댓글 검색 대상으로 삭제되지 않은 댓글을 포함한 List 반환")
    void testSearchByKeywordWithLatest_givenCommentTarget_willReturnList() {
        // given
        StatementRecordingDataProvider provider =
                StatementRecordingDataProvider.create(createReadModelResult(testSearchPostReadModelList));
        SearchPostRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<SearchPostReadModel> result = searchFirstPageWithLatest(
                repository, SearchKeyword.create(THREE_LETTER_KEYWORD), TITLE_CONTENT_COMMENT, testSearcherId);

        // then
        assertThat(result).isEqualTo(testSearchPostReadModelList);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .startsWith("with matched_comments as (select distinct comm_comment.post_ulid from comm_comment "
                        + "where (comm_comment.is_deleted_softly = false "
                        + "and comm_comment.is_deleted_by_abuse_report = false and comm_comment.content ilike ? escape '$'))")
                .contains("left outer join matched_comments on comm_post.ulid = matched_comments.post_ulid")
                .contains("or matched_comments.post_ulid is not null)");
        assertThat(statement.bindings())
                .startsWith(THREE_LETTER_PATTERN, THREE_LETTER_PATTERN, THREE_LETTER_PATTERN);
    }

    @Test
    @DisplayName("카테고리로 List 반환")
    void testSearchByKeywordWithLatest_givenCategories_willReturnList() {
        // given
        StatementRecordingDataProvider provider =
                StatementRecordingDataProvider.create(createReadModelResult(testSearchPostReadModelList));
        SearchPostRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<SearchPostReadModel> result = repository.searchByKeywordWithLatest(
                SearchKeyword.create(THREE_LETTER_KEYWORD), TITLE, TEST_COMM_PRIMARY_CATEGORY_ID,
                List.of(TEST_COMM_SECONDARY_CATEGORY_ID_2, TEST_COMM_SECONDARY_CATEGORY_ID_3),
                testEmptySearchPostId, testEmptySearchPostPublishedAt, testSearchResultListSize, testSearcherId);

        // then
        assertThat(result).isEqualTo(testSearchPostReadModelList);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).contains(PUBLISHED_POST_CONDITION
                + "comm_post.pri_cate_id = ? and comm_post.seco_cate_id in (?, ?) and comm_post.title ilike ? escape '$')");
        assertThat(statement.bindings()).startsWith(TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORY_ID_2,
                TEST_COMM_SECONDARY_CATEGORY_ID_3, THREE_LETTER_PATTERN);
    }

    @Test
    @DisplayName("두 글자 키워드로 어절 앞부분이 일치하는 List 반환")
    void testSearchByKeywordWithLatest_givenTwoLetterKeyword_willReturnList() {
        // given
        StatementRecordingDataProvider provider =
                StatementRecordingDataProvider.create(createReadModelResult(testSearchPostReadModelList));
        SearchPostRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<SearchPostReadModel> result =
                searchFirstPageWithLatest(repository, testSearchKeyword, TITLE, testSearcherId);

        // then
        assertThat(result).isEqualTo(testSearchPostReadModelList);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).contains(PUBLISHED_POST_CONDITION
                + "(comm_post.title ilike ? escape '$' or comm_post.title ilike ? escape '$'))");
        assertThat(statement.bindings()).startsWith("장미%", "% 장미%", 0);
    }

    @Test
    @DisplayName("한 글자 키워드로 어절이 일치하는 List 반환")
    void testSearchByKeywordWithLatest_givenOneLetterKeyword_willReturnList() {
        // given
        StatementRecordingDataProvider provider =
                StatementRecordingDataProvider.create(createReadModelResult(testSearchPostReadModelList));
        SearchPostRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<SearchPostReadModel> result =
                searchFirstPageWithLatest(repository, SearchKeyword.create("꽃"), TITLE, testSearcherId);

        // then
        assertThat(result).isEqualTo(testSearchPostReadModelList);
        assertThat(provider.getOnlyRecordedStatement().bindings()).startsWith("꽃%", "% 꽃 %", "%꽃", 0);
    }

    @ParameterizedTest
    @CsvSource({"%%%, %$%$%$%%", "___, %$_$_$_%", "$$$, %$$$$$$%", "\\\\\\, %\\\\\\%"})
    @DisplayName("와일드카드 문자로 이루어진 키워드로 이스케이프한 List 반환")
    void testSearchByKeywordWithLatest_givenWildcardKeyword_willReturnList(String keyword, String escapedPattern) {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createResult());
        SearchPostRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<SearchPostReadModel> result =
                searchFirstPageWithLatest(repository, SearchKeyword.create(keyword), TITLE, testSearcherId);

        // then
        assertThat(result).isEmpty();
        assertThat(provider.getOnlyRecordedStatement().bindings()).startsWith(escapedPattern, 0);
    }

    @Test
    @DisplayName("빈 검색자 식별자로 좋아요와 북마크 여부가 false인 List 반환")
    void testSearchByKeywordWithLatest_givenEmptySearcherId_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createResult());
        SearchPostRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<SearchPostReadModel> result = searchFirstPageWithLatest(
                repository, SearchKeyword.create(THREE_LETTER_KEYWORD), TITLE, SearcherId.create(null));

        // then
        assertThat(result).isEmpty();
        assertThat(provider.getOnlyRecordedStatement().sql())
                .contains("false as isLiked, false as isBookmarked")
                .doesNotContain("comm_post_like", "comm_post_bookmark");
    }

    @Test
    @DisplayName("키워드로 정확도순 List 반환")
    void testSearchByKeywordWithRelevance_givenKeyword_willReturnList() {
        // given
        StatementRecordingDataProvider provider =
                StatementRecordingDataProvider.create(createReadModelResult(testSearchPostReadModelList));
        SearchPostRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<SearchPostReadModel> result = searchFirstPageWithRelevance(
                repository, SearchKeyword.create(THREE_LETTER_KEYWORD), TITLE_CONTENT_COMMENT);

        // then
        assertThat(result).isEqualTo(testSearchPostReadModelList);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .startsWith("with matched_comments as (select comm_comment.post_ulid, "
                        + "max(word_similarity(?, comm_comment.content)) as comment_wsim, "
                        + "bool_or((comm_comment.content ilike ? escape '$')) as has_matched_comment from comm_comment "
                        + "where (comm_comment.is_deleted_softly = false "
                        + "and comm_comment.is_deleted_by_abuse_report = false and ((comm_comment.content %> ?) "
                        + "or comm_comment.content ilike ? escape '$')) group by comm_comment.post_ulid)")
                .contains("case when comm_post.title ilike ? escape '$' then ? "
                        + "when comm_post.content_text ilike ? escape '$' then ? "
                        + "when matched_comments.has_matched_comment = true then ? else ? end as impo")
                .contains("greatest(coalesce(word_similarity(?, comm_post.title), ?), "
                        + "coalesce(word_similarity(?, comm_post.content_text), ?), "
                        + "coalesce(matched_comments.comment_wsim, ?)) as max_wsim")
                .contains(PUBLISHED_POST_CONDITION + "((comm_post.title %> ?) or comm_post.title ilike ? escape '$' "
                        + "or (comm_post.content_text %> ?) or comm_post.content_text ilike ? escape '$' "
                        + "or matched_comments.post_ulid is not null))")
                .contains(UNFILTERED_EVALUATED_HITS)
                .endsWith(" order by e_hits.impo desc, "
                        + "case when e_hits.impo in (?, ?, ?) then e_hits.published_at else ? end desc nulls last, "
                        + "case when e_hits.impo = ? then e_hits.max_wsim else ? end desc nulls last, "
                        + "e_hits.ulid desc fetch next ? rows only");
        assertThat(statement.bindings())
                .startsWith(THREE_LETTER_KEYWORD, THREE_LETTER_PATTERN, THREE_LETTER_KEYWORD, THREE_LETTER_PATTERN,
                        THREE_LETTER_PATTERN, 4, THREE_LETTER_PATTERN, 3, 2, 1)
                .endsWith(2, 3, 4, null, 1, null, TEST_SEARCH_POST_SIZE + 1L);
    }

    @Test
    @DisplayName("두 글자 키워드로 단어 유사도만으로 조회한 정확도순 List 반환")
    void testSearchByKeywordWithRelevance_givenTwoLetterKeyword_willReturnList() {
        // given
        StatementRecordingDataProvider provider =
                StatementRecordingDataProvider.create(createReadModelResult(testSearchPostReadModelList));
        SearchPostRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<SearchPostReadModel> result = searchFirstPageWithRelevance(repository, testSearchKeyword, TITLE_CONTENT);

        // then
        assertThat(result).isEqualTo(testSearchPostReadModelList);
        assertThat(provider.getOnlyRecordedStatement().sql())
                .contains(PUBLISHED_POST_CONDITION + "((comm_post.title %> ?) or (comm_post.content_text %> ?)))")
                .doesNotContain("matched_comments");
    }

    @Test
    @DisplayName("커서로 커서 이후의 정확도순 List 반환")
    void testSearchByKeywordWithRelevance_givenCursor_willReturnList() {
        // given
        StatementRecordingDataProvider provider =
                StatementRecordingDataProvider.create(createReadModelResult(List.of(testSearchPostReadModel2)));
        SearchPostRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<SearchPostReadModel> result = repository.searchByKeywordWithRelevance(
                testSearchKeyword, TITLE, null, null, testSearchPostId, testSearchPostPublishedAt,
                testSearchPostImportanceTitle, testSearchKeywordSimilarity08, testSearchResultListSize, testSearcherId);

        // then
        assertThat(result).containsExactly(testSearchPostReadModel2);
        int importance = testSearchPostImportanceTitle.getValue();
        Timestamp publishedAt = Timestamp.valueOf(TEST_POST_PUBLISHED_AT);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).contains("evaluated_hits as (select * from search_hits where (search_hits.impo < ? "
                + "or (search_hits.impo = ? and search_hits.impo in (?, ?, ?) "
                + "and (search_hits.published_at < cast(? as timestamp) "
                + "or (search_hits.published_at = cast(? as timestamp) and search_hits.ulid < ?))) "
                + "or (search_hits.impo = ? and search_hits.impo = ? "
                + "and (search_hits.max_wsim < cast(? as double precision) "
                + "or (search_hits.max_wsim = cast(? as double precision) and search_hits.ulid < ?)))))");
        assertThat(statement.bindings()).containsSequence(importance, importance, 2, 3, 4, publishedAt, publishedAt,
                TEST_POST_ULID, importance, 1, TEST_SEARCH_KEYWORD_SIMILARITY_0_8, TEST_SEARCH_KEYWORD_SIMILARITY_0_8,
                TEST_POST_ULID);
    }

    private SearchPostRepositoryJooqAdapter createRepository(StatementRecordingDataProvider provider) {
        return new SearchPostRepositoryJooqAdapter(provider.createDslContext(), new SearchJooqMapper());
    }

    private List<SearchPostReadModel> searchFirstPageWithLatest(
            SearchPostRepositoryJooqAdapter repository, SearchKeyword keyword, SearchPostTarget target, SearcherId searcherId) {
        return repository.searchByKeywordWithLatest(keyword, target, null, null,
                testEmptySearchPostId, testEmptySearchPostPublishedAt, testSearchResultListSize, searcherId);
    }

    private List<SearchPostReadModel> searchFirstPageWithRelevance(
            SearchPostRepositoryJooqAdapter repository, SearchKeyword keyword, SearchPostTarget target) {
        return repository.searchByKeywordWithRelevance(keyword, target, null, null,
                testEmptySearchPostId, testEmptySearchPostPublishedAt, testEmptySearchPostImportance,
                testEmptySearchKeywordSimilarity, testSearchResultListSize, testSearcherId);
    }

    private Result<?> createReadModelResult(List<SearchPostReadModel> readModels) {
        return createResult(readModels.stream()
                .map(readModel -> new Object[]{
                        readModel.ulid(), readModel.primaryCategory(), readModel.secondaryCategory(), readModel.nickname(),
                        readModel.isWithdrawn(), readModel.title(), JSONB.valueOf(readModel.content().toString()), readModel.thumbnailPath(),
                        readModel.likeCount(), readModel.publishedAt(), readModel.commentCount(), readModel.isLiked(),
                        readModel.isBookmarked(), readModel.importance(), readModel.maxWordSimilarity()})
                .toArray(Object[][]::new));
    }
}
