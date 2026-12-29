package kr.modusplant.domains.post.framework.outbound.jooq.repository;

import kr.modusplant.domains.post.common.util.domain.vo.AuthorIdTestUtils;
import kr.modusplant.domains.post.common.util.domain.vo.PostIdTestUtils;
import kr.modusplant.domains.post.common.util.usecase.model.PostReadModelTestUtils;
import kr.modusplant.domains.post.framework.outbound.jooq.mapper.PostJooqMapperImpl;
import kr.modusplant.domains.post.usecase.record.DraftPostReadModel;
import kr.modusplant.domains.post.usecase.record.PostSummaryReadModel;
import kr.modusplant.shared.library.jackson.JacksonConfig;
import kr.modusplant.shared.library.jackson.ObjectMapperHolder;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.jooq.JSONB;
import org.jooq.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;

import java.util.Arrays;
import java.util.List;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID2;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;

class PostQueryForMemberRepositoryJooqAdapterTest implements AuthorIdTestUtils, PostIdTestUtils, PostReadModelTestUtils {
    private static final int PAGE = 1;
    private static final int SIZE = 2;
    private static final long OFFSET = 2L;
    private static final long TOTAL_ELEMENTS = 3L;
    private static final String OFFSET_AND_LIMIT = " offset ? rows fetch next ? rows only";
    private static final String IS_LIKED_FIELD = "exists (select 1 as one from comm_post_like "
            + "where (comm_post_like.post_ulid = comm_post.ulid and comm_post_like.memb_uuid = cast(? as uuid))) as isLiked";
    private static final String IS_BOOKMARKED_FIELD = "exists (select 1 as one from comm_post_bookmark "
            + "where (comm_post_bookmark.post_ulid = comm_post.ulid and comm_post_bookmark.memb_uuid = cast(? as uuid))) "
            + "as isBookmarked";
    private static final String COMMENT_COUNT_JOIN = "left outer join (select comm_comment.post_ulid, "
            + "count(*) as comment_count from comm_comment group by comm_comment.post_ulid) as cc on comm_post.ulid = cc.post_ulid";

    @SuppressWarnings("unused")
    private final ObjectMapperHolder objectMapperHolder = new ObjectMapperHolder(JacksonConfig.objectMapper());

    @Test
    @DisplayName("작성자의 식별자로 발행된 게시글의 Page 반환")
    void testFindPublishedByAuthMemberWithOffset_givenAuthorId_willReturnPage() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createCountResult(TOTAL_ELEMENTS), createSummaryResult(TEST_POST_SUMMARY_READ_MODEL));
        PostQueryForMemberRepositoryJooqAdapter repository = createRepository(provider);

        // when
        Page<PostSummaryReadModel> result = repository.findPublishedByAuthMemberWithOffset(testPostAuthorId, PAGE, SIZE);

        // then
        assertPage(result);
        String condition = " where (comm_post.is_published = true "
                + "and comm_post.is_deleted_softly = false and comm_post.auth_memb_uuid = cast(? as uuid))";
        List<RecordedStatement> statements = provider.getRecordedStatements();
        assertThat(statements).hasSize(2);
        assertThat(statements.getFirst().sql()).isEqualTo("select count(*) from comm_post" + condition);
        assertThat(statements.getFirst().bindings()).containsExactly(MEMBER_BASIC_USER_UUID);
        assertThat(statements.getLast().sql())
                .contains(IS_LIKED_FIELD, IS_BOOKMARKED_FIELD, COMMENT_COUNT_JOIN)
                .endsWith(condition + " order by comm_post.published_at desc, comm_post.ulid desc" + OFFSET_AND_LIMIT);
        assertThat(statements.getLast().bindings()).containsExactly(0, MEMBER_BASIC_USER_UUID, MEMBER_BASIC_USER_UUID,
                MEMBER_BASIC_USER_UUID, OFFSET, (long) SIZE);
    }

    @Test
    @DisplayName("발행된 게시글이 없는 작성자의 식별자로 빈 Page 반환")
    void testFindPublishedByAuthMemberWithOffset_givenAuthorIdWithoutPost_willReturnPage() {
        // given
        PostQueryForMemberRepositoryJooqAdapter repository = createRepositoryWithoutPost();

        // when
        Page<PostSummaryReadModel> result = repository.findPublishedByAuthMemberWithOffset(testPostAuthorId, 0, SIZE);

        // then
        assertEmptyPage(result);
    }

    @Test
    @DisplayName("작성자의 식별자로 임시저장 게시글의 Page 반환")
    void testFindDraftByAuthMemberWithOffset_givenAuthorId_willReturnPage() {
        // given
        DraftPostReadModel readModel = TEST_DRAFT_POST_READ_MODEL;
        DraftPostReadModel readModelWithEmptyValue = new DraftPostReadModel(
                TEST_POST_ULID2, readModel.primaryCategory(), null, readModel.title(), null, null, readModel.editedAt());
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createCountResult(4L), createResult(new Object[][]{
                        {readModel.ulid(), readModel.primaryCategory(), readModel.secondaryCategory(), readModel.title(),
                                JSONB.valueOf(readModel.content().toString()), readModel.thumbnailPath(), readModel.editedAt()},
                        {TEST_POST_ULID2, readModel.primaryCategory(), null, readModel.title(), null, null,
                                readModel.editedAt()}}));
        PostQueryForMemberRepositoryJooqAdapter repository = createRepository(provider);

        // when
        Page<DraftPostReadModel> result = repository.findDraftByAuthMemberWithOffset(testPostAuthorId, PAGE, SIZE);

        // then
        assertThat(result.getContent()).containsExactly(readModel, readModelWithEmptyValue);
        assertThat(result.getTotalElements()).isEqualTo(4L);
        String condition = " where (comm_post.is_published = false "
                + "and comm_post.is_deleted_softly = false and comm_post.auth_memb_uuid = cast(? as uuid))";
        List<RecordedStatement> statements = provider.getRecordedStatements();
        assertThat(statements).hasSize(2);
        assertThat(statements.getFirst().sql()).isEqualTo("select count(*) from comm_post" + condition);
        assertThat(statements.getLast().sql())
                .contains("left outer join comm_pri_cate", "left outer join comm_seco_cate")
                .endsWith(condition + " order by comm_post.edited_at desc, comm_post.ulid desc" + OFFSET_AND_LIMIT);
        assertThat(statements.getLast().bindings()).containsExactly(MEMBER_BASIC_USER_UUID, OFFSET, (long) SIZE);
    }

    @Test
    @DisplayName("임시저장 게시글이 없는 작성자의 식별자로 빈 Page 반환")
    void testFindDraftByAuthMemberWithOffset_givenAuthorIdWithoutPost_willReturnPage() {
        // given
        PostQueryForMemberRepositoryJooqAdapter repository = createRepositoryWithoutPost();

        // when
        Page<DraftPostReadModel> result = repository.findDraftByAuthMemberWithOffset(testPostAuthorId, 0, SIZE);

        // then
        assertEmptyPage(result);
    }

    @Test
    @DisplayName("게시글의 식별자 목록으로 목록의 순서를 따르는 List 반환")
    void testFindByIds_givenPostIds_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createSummaryResult(TEST_POST_SUMMARY_READ_MODEL, TEST_POST_SUMMARY_READ_MODEL2));
        PostQueryForMemberRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<PostSummaryReadModel> result =
                repository.findByIds(List.of(testPostId2, testPostId), MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).containsExactly(TEST_POST_SUMMARY_READ_MODEL2, TEST_POST_SUMMARY_READ_MODEL);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .contains(IS_LIKED_FIELD, IS_BOOKMARKED_FIELD, COMMENT_COUNT_JOIN)
                .endsWith(" where (comm_post.ulid in (?, ?) and comm_post.is_deleted_softly = false)");
        assertThat(statement.bindings()).containsExactly(
                0, MEMBER_BASIC_USER_UUID, MEMBER_BASIC_USER_UUID, TEST_POST_ULID2, TEST_POST_ULID);
    }

    @Test
    @DisplayName("비었거나 null인 식별자 목록으로 조회 없이 빈 List 반환")
    void testFindByIds_givenEmptyOrNullPostIds_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create();
        PostQueryForMemberRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<PostSummaryReadModel> resultOfEmpty = repository.findByIds(List.of(), MEMBER_BASIC_USER_UUID);
        List<PostSummaryReadModel> resultOfNull = repository.findByIds(null, MEMBER_BASIC_USER_UUID);

        // then
        assertThat(resultOfEmpty).isEmpty();
        assertThat(resultOfNull).isEmpty();
        assertThat(provider.getRecordedStatements()).isEmpty();
    }

    @Test
    @DisplayName("회원의 식별자로 좋아요한 게시글의 Page 반환")
    void testFindLikedByMemberWithOffset_givenMemberUuid_willReturnPage() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createCountResult(TOTAL_ELEMENTS), createSummaryResult(TEST_POST_SUMMARY_READ_MODEL));
        PostQueryForMemberRepositoryJooqAdapter repository = createRepository(provider);

        // when
        Page<PostSummaryReadModel> result = repository.findLikedByMemberWithOffset(MEMBER_BASIC_USER_UUID, PAGE, SIZE);

        // then
        assertPage(result);
        String table = " from comm_post_like join comm_post on comm_post_like.post_ulid = comm_post.ulid";
        String condition = " where (comm_post.is_published = true "
                + "and comm_post.is_deleted_softly = false and comm_post_like.memb_uuid = cast(? as uuid))";
        List<RecordedStatement> statements = provider.getRecordedStatements();
        assertThat(statements).hasSize(2);
        assertThat(statements.getFirst().sql()).isEqualTo("select count(*)" + table + condition);
        assertThat(statements.getFirst().bindings()).containsExactly(MEMBER_BASIC_USER_UUID);
        assertThat(statements.getLast().sql())
                .contains("? as isLiked", IS_BOOKMARKED_FIELD, table, COMMENT_COUNT_JOIN)
                .endsWith(condition + " order by comm_post_like.created_at desc, comm_post.ulid desc" + OFFSET_AND_LIMIT);
        assertThat(statements.getLast().bindings()).containsExactly(
                0, true, MEMBER_BASIC_USER_UUID, MEMBER_BASIC_USER_UUID, OFFSET, (long) SIZE);
    }

    @Test
    @DisplayName("좋아요한 게시글이 없는 회원의 식별자로 빈 Page 반환")
    void testFindLikedByMemberWithOffset_givenMemberUuidWithoutLike_willReturnPage() {
        // given
        PostQueryForMemberRepositoryJooqAdapter repository = createRepositoryWithoutPost();

        // when
        Page<PostSummaryReadModel> result = repository.findLikedByMemberWithOffset(MEMBER_BASIC_USER_UUID, 0, SIZE);

        // then
        assertEmptyPage(result);
    }

    @Test
    @DisplayName("회원의 식별자로 북마크한 게시글의 Page 반환")
    void testFindBookmarkedByMemberWithOffset_givenMemberUuid_willReturnPage() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createCountResult(TOTAL_ELEMENTS), createSummaryResult(TEST_POST_SUMMARY_READ_MODEL));
        PostQueryForMemberRepositoryJooqAdapter repository = createRepository(provider);

        // when
        Page<PostSummaryReadModel> result =
                repository.findBookmarkedByMemberWithOffset(MEMBER_BASIC_USER_UUID, PAGE, SIZE);

        // then
        assertPage(result);
        String table = " from comm_post_bookmark join comm_post on comm_post_bookmark.post_ulid = comm_post.ulid";
        String condition = " where (comm_post.is_published = true "
                + "and comm_post.is_deleted_softly = false and comm_post_bookmark.memb_uuid = cast(? as uuid))";
        List<RecordedStatement> statements = provider.getRecordedStatements();
        assertThat(statements).hasSize(2);
        assertThat(statements.getFirst().sql()).isEqualTo("select count(*)" + table + condition);
        assertThat(statements.getFirst().bindings()).containsExactly(MEMBER_BASIC_USER_UUID);
        assertThat(statements.getLast().sql())
                .contains(IS_LIKED_FIELD, "? as isBookmarked", table, COMMENT_COUNT_JOIN)
                .endsWith(condition + " order by comm_post_bookmark.created_at desc, comm_post.ulid desc" + OFFSET_AND_LIMIT);
        assertThat(statements.getLast().bindings()).containsExactly(
                0, MEMBER_BASIC_USER_UUID, true, MEMBER_BASIC_USER_UUID, OFFSET, (long) SIZE);
    }

    @Test
    @DisplayName("북마크한 게시글이 없는 회원의 식별자로 빈 Page 반환")
    void testFindBookmarkedByMemberWithOffset_givenMemberUuidWithoutBookmark_willReturnPage() {
        // given
        PostQueryForMemberRepositoryJooqAdapter repository = createRepositoryWithoutPost();

        // when
        Page<PostSummaryReadModel> result =
                repository.findBookmarkedByMemberWithOffset(MEMBER_BASIC_USER_UUID, 0, SIZE);

        // then
        assertEmptyPage(result);
    }

    private PostQueryForMemberRepositoryJooqAdapter createRepository(StatementRecordingDataProvider provider) {
        return new PostQueryForMemberRepositoryJooqAdapter(provider.createDslContext(), new PostJooqMapperImpl());
    }

    private PostQueryForMemberRepositoryJooqAdapter createRepositoryWithoutPost() {
        return createRepository(StatementRecordingDataProvider.create(createCountResult(0L), createResult()));
    }

    private Result<?> createCountResult(long count) {
        return createResult(new Object[][]{{count}});
    }

    private Result<?> createSummaryResult(PostSummaryReadModel... readModels) {
        return createResult(Arrays.stream(readModels)
                .map(readModel -> new Object[]{
                        readModel.ulid(), readModel.primaryCategory(), readModel.secondaryCategory(), readModel.nickname(),
                        readModel.isWithdrawn(), readModel.title(), JSONB.valueOf(readModel.content().toString()), readModel.thumbnailPath(),
                        readModel.likeCount(), readModel.publishedAt(), readModel.commentCount(), readModel.isLiked(),
                        readModel.isBookmarked()})
                .toArray(Object[][]::new));
    }

    private void assertPage(Page<PostSummaryReadModel> page) {
        assertThat(page.getContent()).containsExactly(PostReadModelTestUtils.TEST_POST_SUMMARY_READ_MODEL);
        assertThat(page.getNumber()).isEqualTo(PAGE);
        assertThat(page.getTotalElements()).isEqualTo(TOTAL_ELEMENTS);
        assertThat(page.getTotalPages()).isEqualTo(2);
    }

    private void assertEmptyPage(Page<?> page) {
        assertThat(page.getContent()).isEmpty();
        assertThat(page.getTotalElements()).isZero();
        assertThat(page.getTotalPages()).isZero();
    }
}
