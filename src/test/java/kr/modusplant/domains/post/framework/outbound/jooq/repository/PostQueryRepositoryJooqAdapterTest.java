package kr.modusplant.domains.post.framework.outbound.jooq.repository;

import kr.modusplant.domains.post.common.util.domain.vo.PostIdTestUtils;
import kr.modusplant.domains.post.common.util.usecase.model.PostReadModelTestUtils;
import kr.modusplant.domains.post.domain.exception.EmptyValueException;
import kr.modusplant.domains.post.domain.exception.PostNotFoundException;
import kr.modusplant.domains.post.domain.exception.enums.PostErrorCode;
import kr.modusplant.domains.post.framework.outbound.jooq.mapper.PostJooqMapperImpl;
import kr.modusplant.domains.post.usecase.record.PostDetailDataReadModel;
import kr.modusplant.domains.post.usecase.record.PostDetailReadModel;
import kr.modusplant.domains.post.usecase.record.PostSummaryReadModel;
import kr.modusplant.shared.library.jackson.JacksonConfig;
import kr.modusplant.shared.library.jackson.ObjectMapperHolder;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.jooq.JSONB;
import org.jooq.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_PUBLISHED_AT;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.domains.post.common.constant.PrimaryCategoryConstant.TEST_COMM_PRIMARY_CATEGORY_ID;
import static kr.modusplant.domains.post.common.constant.SecondaryCategoryConstant.*;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PostQueryRepositoryJooqAdapterTest implements PostIdTestUtils, PostReadModelTestUtils {
    private static final int SIZE = 2;
    private static final String ORDER_AND_LIMIT =
            " order by comm_post.published_at desc, comm_post.ulid desc fetch next ? rows only";
    private static final String CURSOR_CONDITION =
            "(comm_post.published_at, comm_post.ulid) < (cast(? as timestamp(6)), ?)";

    @SuppressWarnings("unused")
    private final ObjectMapperHolder objectMapperHolder = new ObjectMapperHolder(JacksonConfig.objectMapper());

    @Test
    @DisplayName("카테고리와 커서 없이 발행된 게시글 List 반환")
    void testFindByCategoryWithCursor_givenNullCategoriesAndNullCursor_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createSummaryResult(TEST_POST_SUMMARY_READ_MODEL, TEST_POST_SUMMARY_READ_MODEL2));
        PostQueryRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<PostSummaryReadModel> result =
                repository.findByCategoryWithCursor(null, null, MEMBER_BASIC_USER_UUID, null, SIZE);

        // then
        assertThat(result).containsExactly(TEST_POST_SUMMARY_READ_MODEL, TEST_POST_SUMMARY_READ_MODEL2);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .contains("coalesce(cc.comment_count, ?) as commentCount")
                .contains("exists (select 1 as one from comm_post_like where (comm_post_like.post_ulid = comm_post.ulid "
                        + "and comm_post_like.memb_uuid = cast(? as uuid))) as isLiked")
                .contains("exists (select 1 as one from comm_post_bookmark where (comm_post_bookmark.post_ulid = comm_post.ulid "
                        + "and comm_post_bookmark.memb_uuid = cast(? as uuid))) as isBookmarked")
                .contains("left outer join (select comm_comment.post_ulid, count(*) as comment_count from comm_comment "
                        + "group by comm_comment.post_ulid) as cc on comm_post.ulid = cc.post_ulid")
                .endsWith("where (comm_post.is_published = true and comm_post.is_deleted_softly = false)" + ORDER_AND_LIMIT);
        assertThat(statement.bindings()).containsExactly(0, MEMBER_BASIC_USER_UUID, MEMBER_BASIC_USER_UUID, SIZE + 1L);
    }

    @Test
    @DisplayName("비회원일 때 회원 식별자 없이 List 반환")
    void testFindByCategoryWithCursor_givenNullMemberUuid_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createResult());
        PostQueryRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<PostSummaryReadModel> result = repository.findByCategoryWithCursor(null, null, null, null, SIZE);

        // then
        assertThat(result).isEmpty();
        assertThat(provider.getOnlyRecordedStatement().bindings()).containsExactly(0, null, null, SIZE + 1L);
    }

    @Test
    @DisplayName("1차 카테고리와 2차 카테고리로 List 반환")
    void testFindByCategoryWithCursor_givenCategories_willReturnList() {
        // given
        StatementRecordingDataProvider provider =
                StatementRecordingDataProvider.create(createSummaryResult(TEST_POST_SUMMARY_READ_MODEL));
        PostQueryRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<PostSummaryReadModel> result = repository.findByCategoryWithCursor(TEST_COMM_PRIMARY_CATEGORY_ID,
                List.of(TEST_COMM_SECONDARY_CATEGORY_ID_2, TEST_COMM_SECONDARY_CATEGORY_ID_3),
                MEMBER_BASIC_USER_UUID, null, SIZE);

        // then
        assertThat(result).containsExactly(TEST_POST_SUMMARY_READ_MODEL);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).endsWith("where (comm_post.is_published = true "
                + "and comm_post.is_deleted_softly = false and comm_post.pri_cate_id = ? "
                + "and comm_post.seco_cate_id in (?, ?))" + ORDER_AND_LIMIT);
        assertThat(statement.bindings()).endsWith(TEST_COMM_PRIMARY_CATEGORY_ID, TEST_COMM_SECONDARY_CATEGORY_ID_2,
                TEST_COMM_SECONDARY_CATEGORY_ID_3, SIZE + 1L);
    }

    @Test
    @DisplayName("1차 카테고리 없이 2차 카테고리로 조회 시 예외 반환")
    void testFindByCategoryWithCursor_givenSecondaryCategoryWithoutPrimaryCategory_willThrowException() {
        // given
        PostQueryRepositoryJooqAdapter repository = createRepository(StatementRecordingDataProvider.create());

        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class,
                () -> repository.findByCategoryWithCursor(null, List.of(TEST_COMM_SECONDARY_CATEGORY_ID_1),
                        MEMBER_BASIC_USER_UUID, null, SIZE));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.EMPTY_CATEGORY_ID);
    }

    @Test
    @DisplayName("커서로 커서 이후의 게시글 List 반환")
    void testFindByCategoryWithCursor_givenCursor_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createResult(new Object[][]{{TEST_POST_PUBLISHED_AT}}), createSummaryResult(TEST_POST_SUMMARY_READ_MODEL2));
        PostQueryRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<PostSummaryReadModel> result =
                repository.findByCategoryWithCursor(null, null, MEMBER_BASIC_USER_UUID, TEST_POST_ULID, SIZE);

        // then
        assertThat(result).containsExactly(TEST_POST_SUMMARY_READ_MODEL2);
        List<RecordedStatement> statements = provider.getRecordedStatements();
        assertThat(statements).hasSize(2);
        assertThat(statements.getFirst().sql())
                .isEqualTo("select comm_post.published_at from comm_post where comm_post.ulid = ?");
        assertThat(statements.getFirst().bindings()).containsExactly(TEST_POST_ULID);
        assertThat(statements.getLast().sql())
                .endsWith("where (comm_post.is_published = true and comm_post.is_deleted_softly = false and "
                        + CURSOR_CONDITION + ")" + ORDER_AND_LIMIT);
        assertThat(statements.getLast().bindings())
                .endsWith(Timestamp.valueOf(TEST_POST_PUBLISHED_AT), TEST_POST_ULID, SIZE + 1L);
    }

    @Test
    @DisplayName("보관된 게시글의 커서로 List 반환")
    void testFindByCategoryWithCursor_givenArchivedPostCursor_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createResult(),
                createResult(new Object[][]{{TEST_POST_PUBLISHED_AT}}), createSummaryResult(TEST_POST_SUMMARY_READ_MODEL2));
        PostQueryRepositoryJooqAdapter repository = createRepository(provider);

        // when
        List<PostSummaryReadModel> result =
                repository.findByCategoryWithCursor(null, null, MEMBER_BASIC_USER_UUID, TEST_POST_ULID, SIZE);

        // then
        assertThat(result).containsExactly(TEST_POST_SUMMARY_READ_MODEL2);
        List<RecordedStatement> statements = provider.getRecordedStatements();
        assertThat(statements).hasSize(3);
        assertThat(statements.get(1).sql()).isEqualTo(
                "select comm_post_archive.published_at from comm_post_archive where comm_post_archive.ulid = ?");
        assertThat(statements.get(1).bindings()).containsExactly(TEST_POST_ULID);
        assertThat(statements.getLast().sql()).contains(CURSOR_CONDITION);
    }

    @Test
    @DisplayName("존재하지 않는 게시글의 커서로 조회 시 예외 반환")
    void testFindByCategoryWithCursor_givenNotFoundCursor_willThrowException() {
        // given
        PostQueryRepositoryJooqAdapter repository =
                createRepository(StatementRecordingDataProvider.create(createResult(), createResult()));

        // when
        PostNotFoundException exception = assertThrows(PostNotFoundException.class,
                () -> repository.findByCategoryWithCursor(null, null, MEMBER_BASIC_USER_UUID, TEST_POST_ULID, SIZE));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(PostErrorCode.POST_NOT_FOUND);
    }

    @Test
    @DisplayName("게시글의 식별자로 PostDetailReadModel의 Optional 반환")
    void testFindPostDetailByPostId_givenPostId_willReturnOptional() {
        // given
        PostDetailReadModel readModel = TEST_PUBLISHED_POST_DETAIL_READ_MODEL;
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createResult(new Object[][]{{
                readModel.ulid(), readModel.primaryCategoryId(), readModel.primaryCategory(),
                readModel.secondaryCategoryId(), readModel.secondaryCategory(), readModel.authorUuid(),
                readModel.nickname(), readModel.isWithdrawn(), readModel.imagePath(), readModel.title(),
                JSONB.valueOf(readModel.content().toString()), readModel.likeCount(), readModel.isPublished(),
                readModel.publishedAt(), readModel.editedAt(), readModel.isLiked(), readModel.isBookmarked()}}));
        PostQueryRepositoryJooqAdapter repository = createRepository(provider);

        // when
        Optional<PostDetailReadModel> result = repository.findPostDetailByPostId(testPostId, MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).contains(readModel);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .contains("left outer join site_member_prof on site_member.uuid = site_member_prof.uuid")
                .endsWith("where (comm_post.ulid = ? and comm_post.is_deleted_softly = false "
                        + "and comm_post.is_published = true)");
        assertThat(statement.bindings()).containsExactly(MEMBER_BASIC_USER_UUID, MEMBER_BASIC_USER_UUID, TEST_POST_ULID);
    }

    @Test
    @DisplayName("존재하지 않는 게시글의 식별자로 빈 Optional 반환")
    void testFindPostDetailByPostId_givenNotFoundPostId_willReturnOptional() {
        // given
        PostQueryRepositoryJooqAdapter repository =
                createRepository(StatementRecordingDataProvider.create(createResult()));

        // when
        Optional<PostDetailReadModel> result = repository.findPostDetailByPostId(testPostId, MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("게시글의 식별자로 PostDetailDataReadModel의 Optional 반환")
    void testFindPostDetailDataByPostId_givenPostId_willReturnOptional() {
        // given
        PostDetailDataReadModel readModel = TEST_DRAFT_POST_DETAIL_DATA_READ_MODEL;
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createResult(new Object[][]{{
                readModel.ulid(), readModel.primaryCategoryId(), readModel.primaryCategory(),
                readModel.secondaryCategoryId(), readModel.secondaryCategory(), readModel.authorUuid(),
                readModel.nickname(), readModel.isWithdrawn(), readModel.title(),
                JSONB.valueOf(readModel.content().toString()),
                readModel.thumbnailPath(), readModel.isPublished(), readModel.publishedAt(), readModel.editedAt()}}));
        PostQueryRepositoryJooqAdapter repository = createRepository(provider);

        // when
        Optional<PostDetailDataReadModel> result = repository.findPostDetailDataByPostId(testPostId);

        // then
        assertThat(result).contains(readModel);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .contains("from comm_post left outer join comm_pri_cate on comm_post.pri_cate_id = comm_pri_cate.id "
                        + "left outer join comm_seco_cate on comm_post.seco_cate_id = comm_seco_cate.id")
                .endsWith("where (comm_post.ulid = ? and comm_post.is_deleted_softly = false)");
        assertThat(statement.bindings()).containsExactly(TEST_POST_ULID);
    }

    private PostQueryRepositoryJooqAdapter createRepository(StatementRecordingDataProvider provider) {
        return new PostQueryRepositoryJooqAdapter(provider.createDslContext(), new PostJooqMapperImpl());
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
}
