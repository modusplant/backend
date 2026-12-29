package kr.modusplant.domains.comment.framework.outbound.jooq.repository;

import kr.modusplant.domains.comment.common.util.domain.vo.*;
import kr.modusplant.domains.comment.domain.enums.CommentDeletionType;
import kr.modusplant.domains.comment.usecase.model.CommentOfAuthorReadModel;
import kr.modusplant.domains.comment.usecase.model.CommentOfPostReadModel;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import org.jooq.*;
import org.jooq.Record;
import org.jooq.impl.DSL;
import org.jooq.tools.jdbc.MockConnection;
import org.jooq.tools.jdbc.MockDataProvider;
import org.jooq.tools.jdbc.MockResult;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class CommentQueryJooqRepositoryTest implements
        ParentPostIdTestUtils, CommentPathTestUtils,
        CommentContentTestUtils, ReplyToCommentPathTestUtils, CommentPageSizeTestUtils,
        CommentAuthorIdTestUtils, CommentViewerIdTestUtils {

    private final LocalDateTime testDateTime = LocalDateTime.parse("2025-10-16 14:30:45", DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

    private CommentQueryJooqRepository createRepository(MockDataProvider provider) {
        MockConnection connection = new MockConnection(provider);
        DSLContext dsl = DSL.using(connection, SQLDialect.POSTGRES);
        return new CommentQueryJooqRepository(dsl);
    }

    @Test
    @DisplayName("게시글의 식별자와 댓글 경로로 댓글 엔티티가 존재하는지 확인")
    void testIsCommentExists_willReturnTrue() {
        // given
        MockDataProvider provider = ctx -> {
            Object[] bindings = ctx.bindings();

            if (bindings[0].equals(testParentPostId.getValue()) && bindings[1].equals(testCommentPath.getValue())) {
                DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
                Field<Boolean> existsField = DSL.field("exists", Boolean.class);
                Result<Record1<Boolean>> result = dsl.newResult(existsField);
                result.add(dsl.newRecord(existsField).values(true));

                return new MockResult[] { new MockResult(0, result)};
            }
            return new MockResult[] { new MockResult(0, null) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        boolean result = repository.isCommentExists(testParentPostId.getValue(), testCommentPath.getValue());

        // then
        assertThat(result).isEqualTo(true);
    }

    @Test
    @DisplayName("게시글의 식별자와 댓글 경로로 삭제된 댓글인지 확인 시 True 반환")
    void testIsCommentDeleted_givenDeletedComment_willReturnTrue() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createExistsResult(true));
        CommentQueryJooqRepository repository = new CommentQueryJooqRepository(provider.createDslContext());

        // when
        boolean result = repository.isCommentDeleted(testParentPostId.getValue(), testCommentPath.getValue());

        // then
        assertThat(result).isEqualTo(true);
        assertThat(provider.getOnlyRecordedStatement().sql()).contains("not ("
                + "comm_comment.is_deleted_softly = false and comm_comment.is_deleted_by_abuse_report = false)");
        assertThat(provider.getOnlyRecordedStatement().bindings())
                .containsExactly(testParentPostId.getValue(), testCommentPath.getValue());
    }

    @Test
    @DisplayName("게시글의 식별자와 댓글 경로로 삭제되지 않은 댓글인지 확인 시 False 반환")
    void testIsCommentDeleted_givenNotDeletedComment_willReturnFalse() {
        // given
        MockDataProvider provider = ctx -> {
            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            Field<Boolean> existsField = DSL.field("exists", Boolean.class);
            Result<Record1<Boolean>> result = dsl.newResult(existsField);
            result.add(dsl.newRecord(existsField).values(false));
            return new MockResult[] { new MockResult(0, result) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        boolean result = repository.isCommentDeleted(testParentPostId.getValue(), testCommentPath.getValue());

        // then
        assertThat(result).isEqualTo(false);
    }

    @Test
    @DisplayName("게시글의 식별자, 댓글 경로, 작성자 식별자로 작성자 본인의 댓글인지 확인 시 True 반환")
    void testIsCommentWrittenByAuthor_givenCommentWrittenByAuthor_willReturnTrue() {
        // given
        MockDataProvider provider = ctx -> {
            Object[] bindings = ctx.bindings();
            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            Field<Boolean> existsField = DSL.field("exists", Boolean.class);
            Result<Record1<Boolean>> result = dsl.newResult(existsField);
            result.add(dsl.newRecord(existsField).values(
                    bindings[0].equals(testParentPostId.getValue())
                            && bindings[1].equals(testCommentPath.getValue())
                            && bindings[2].equals(testCommentAuthorId.getValue())));
            return new MockResult[] { new MockResult(0, result) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        boolean result = repository.isCommentWrittenByAuthor(testParentPostId.getValue(), testCommentPath.getValue(), testCommentAuthorId.getValue());

        // then
        assertThat(result).isEqualTo(true);
    }

    @Test
    @DisplayName("게시글의 식별자, 댓글 경로, 작성자 식별자로 작성자 본인의 댓글이 아닌지 확인 시 False 반환")
    void testIsCommentWrittenByAuthor_givenCommentNotWrittenByAuthor_willReturnFalse() {
        // given
        MockDataProvider provider = ctx -> {
            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            Field<Boolean> existsField = DSL.field("exists", Boolean.class);
            Result<Record1<Boolean>> result = dsl.newResult(existsField);
            result.add(dsl.newRecord(existsField).values(false));
            return new MockResult[] { new MockResult(0, result) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        boolean result = repository.isCommentWrittenByAuthor(testParentPostId.getValue(), testCommentPath.getValue(), testCommentAuthorId.getValue());

        // then
        assertThat(result).isEqualTo(false);
    }

    @Test
    @DisplayName("게시글의 식별자로 댓글 읽기 모델 목록 가져오기")
    void testFindByPost_givenValidPostId_willReturnCommentOfPostReadModelList() {
        // given
        MockDataProvider provider = ctx -> {
            Result<Record> result = createCommentOfPostResult(testCommentPath.getValue());
            result.getFirst().fromArray("profile.png", "nickname", false, testCommentPath.getValue(),
                    testCommentContent.getValue(), 3, true, testDateTime, false, false, true, testDateTime,
                    testReplyToCommentPath.getValue(), testReplyToCommentPath.getValue(), "replyToNickname",
                    true, false, false);
            return new MockResult[] { new MockResult(1, result) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        List<CommentOfPostReadModel> result = repository.findByPost(testParentPostId.getValue(), testCommentViewerId.getValue());

        // then
        assertThat(result).hasSize(1);
        CommentOfPostReadModel readModel = result.getFirst();
        assertThat(readModel.profileImage()).isEqualTo("profile.png");
        assertThat(readModel.nickname()).isEqualTo("nickname");
        assertThat(readModel.isWithdrawn()).isFalse();
        assertThat(readModel.path()).isEqualTo(testCommentPath.getValue());
        assertThat(readModel.content()).isEqualTo(testCommentContent.getValue());
        assertThat(readModel.likeCount()).isEqualTo(3);
        assertThat(readModel.isLiked()).isTrue();
        assertThat(readModel.createdAt()).isEqualTo(testDateTime.withNano(0));
        assertThat(readModel.updatedAt()).isEqualTo(testDateTime.withNano(0));
        assertThat(readModel.isDeleted()).isFalse();
        assertThat(readModel.deletionType()).isNull();
        assertThat(readModel.isChosen()).isTrue();
        assertThat(readModel.replyToPath()).isEqualTo(testReplyToCommentPath.getValue());
        assertThat(readModel.replyToIsExisted()).isTrue();
        assertThat(readModel.replyToNickname()).isEqualTo("replyToNickname");
        assertThat(readModel.replyToIsDeleted()).isTrue();
        assertThat(readModel.replyToDeletionType()).isEqualTo(CommentDeletionType.SOFT);
    }

    @ParameterizedTest
    @CsvSource({"true, false, SOFT", "false, true, ABUSE_REPORT", "true, true, SOFT"})
    @DisplayName("삭제된 댓글과 답글 대상의 삭제 유형을 담은 CommentOfPostReadModel 목록 반환")
    void testFindByPost_givenDeletedComment_willReturnCommentOfPostReadModelList(
            boolean isDeletedSoftly, boolean isDeletedByAbuseReport, CommentDeletionType deletionType) {
        // given
        MockDataProvider provider = ctx -> {
            Result<Record> result = createCommentOfPostResult(testCommentPath.getValue());
            result.getFirst().fromArray("profile.png", "nickname", false, testCommentPath.getValue(),
                    testCommentContent.getValue(), 3, true, testDateTime, isDeletedSoftly, isDeletedByAbuseReport,
                    false, testDateTime, testReplyToCommentPath.getValue(), testReplyToCommentPath.getValue(),
                    "replyToNickname", isDeletedSoftly, isDeletedByAbuseReport, false);
            return new MockResult[] { new MockResult(result.size(), result) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        List<CommentOfPostReadModel> result = repository.findByPost(testParentPostId.getValue(), testCommentViewerId.getValue());

        // then
        CommentOfPostReadModel readModel = result.getFirst();
        assertThat(readModel.isDeleted()).isTrue();
        assertThat(readModel.deletionType()).isEqualTo(deletionType);
        assertThat(readModel.replyToIsDeleted()).isTrue();
        assertThat(readModel.replyToDeletionType()).isEqualTo(deletionType);
    }

    @Test
    @DisplayName("답글 대상 삭제 여부가 NULL인 경우 CommentOfPostReadModelList 반환")
    void testFindByPost_givenNullReplyToIsDeleted_willReturnCommentOfPostReadModelList() {
        // given: a root comment has no reply target, so the LEFT JOIN yields NULL for its deletion columns
        MockDataProvider provider = ctx -> {
            Result<Record> result = createCommentOfPostResult(testCommentPath.getValue());
            result.getFirst().fromArray("profile.png", "nickname", false, testCommentPath.getValue(),
                    testCommentContent.getValue(), 3, true, testDateTime, false, false, true, testDateTime,
                    null, null, null, null, null, null);
            return new MockResult[] { new MockResult(1, result) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        List<CommentOfPostReadModel> result = repository.findByPost(testParentPostId.getValue(), testCommentViewerId.getValue());

        // then
        assertThat(result).hasSize(1);
        CommentOfPostReadModel readModel = result.getFirst();
        assertThat(readModel.replyToPath()).isNull();
        assertThat(readModel.replyToIsExisted()).isFalse();
        assertThat(readModel.replyToNickname()).isNull();
        assertThat(readModel.replyToIsDeleted()).isFalse();
        assertThat(readModel.replyToDeletionType()).isNull();
    }

    @Test
    @DisplayName("답글 대상 행이 없는 경우 답글 대상 존재 여부가 false인 CommentOfPostReadModelList 반환")
    void testFindByPost_givenMissingReplyToComment_willReturnCommentOfPostReadModelList() {
        // given: the reply target was hard-deleted, so the LEFT JOIN yields NULL for every reply-target column
        MockDataProvider provider = ctx -> {
            Result<Record> result = createCommentOfPostResult(testCommentPath.getValue());
            result.getFirst().fromArray("profile.png", "nickname", false, testCommentPath.getValue(),
                    testCommentContent.getValue(), 3, true, testDateTime, false, false, true, testDateTime,
                    testReplyToCommentPath.getValue(), null, null, null, null, null);
            return new MockResult[] { new MockResult(1, result) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        List<CommentOfPostReadModel> result = repository.findByPost(testParentPostId.getValue(), testCommentViewerId.getValue());

        // then
        assertThat(result).hasSize(1);
        CommentOfPostReadModel readModel = result.getFirst();
        assertThat(readModel.replyToPath()).isEqualTo(testReplyToCommentPath.getValue());
        assertThat(readModel.replyToIsExisted()).isFalse();
        assertThat(readModel.replyToNickname()).isNull();
        assertThat(readModel.replyToIsDeleted()).isFalse();
        assertThat(readModel.replyToDeletionType()).isNull();
    }

    @Test
    @DisplayName("게시글의 식별자로 루트와 답글 모두 경로 순으로 조회하는 활동 수행")
    void testFindByPost_givenValidPostId_willProcessAction() {
        // given: MockDataProvider does not execute ORDER BY / JOIN, so assert the ordering
        // contract against the generated SQL text instead of the returned row order
        String[] capturedSql = new String[1];
        MockDataProvider provider = ctx -> {
            capturedSql[0] = ctx.sql().toLowerCase();
            Result<Record> result = createCommentOfPostResult(testCommentPath.getValue());
            return new MockResult[] { new MockResult(result.size(), result) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        repository.findByPost(testParentPostId.getValue(), testCommentViewerId.getValue());

        // then
        String sql = capturedSql[0];
        int orderByIndex = sql.indexOf("order by");
        assertThat(orderByIndex).isGreaterThanOrEqualTo(0);
        String orderByClause = sql.substring(orderByIndex);
        assertThat(orderByClause).doesNotContain("desc");
        assertThat(orderByClause).containsSubsequence(
                "\"path_1_depth_value\" asc", "\"path_2_depth_value\" asc nulls first");
    }

    @Test
    @DisplayName("프로필 행이 없는 탈퇴한 저자의 댓글도 CommentOfPostReadModel 목록에 포함하여 반환")
    void testFindByPost_givenWithdrawnAuthorsWithoutProfile_willReturnCommentOfPostReadModelList() {
        // given: MockDataProvider does not execute JOIN, so assert the outer join of the profile against the SQL text
        List<String> capturedSql = new ArrayList<>();
        MockDataProvider provider = ctx -> {
            capturedSql.add(ctx.sql().toLowerCase());
            Result<Record> result = createCommentOfPostResult(testCommentPath.getValue());
            result.getFirst().fromArray(null, null, true, testCommentPath.getValue(),
                    testCommentContent.getValue(), 3, true, testDateTime, false, false, true, testDateTime,
                    testReplyToCommentPath.getValue(), testReplyToCommentPath.getValue(), null, false, false, true);
            return new MockResult[] { new MockResult(result.size(), result) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        List<CommentOfPostReadModel> result = repository.findByPost(testParentPostId.getValue(), testCommentViewerId.getValue());

        // then
        assertThat(capturedSql.getFirst()).containsPattern("left outer join \"public\".\"site_member_prof\"");
        assertThat(result).hasSize(1);
        CommentOfPostReadModel readModel = result.getFirst();
        assertThat(readModel.profileImage()).isNull();
        assertThat(readModel.nickname()).isNull();
        assertThat(readModel.isWithdrawn()).isTrue();
        assertThat(readModel.content()).isEqualTo(testCommentContent.getValue());
        assertThat(readModel.replyToIsExisted()).isTrue();
        assertThat(readModel.replyToNickname()).isNull();
        assertThat(readModel.replyToIsWithdrawn()).isTrue();
    }

    @Test
    @DisplayName("댓글 저자들의 최신 탈퇴 시각 반환")
    void testFindLatestAuthorWithdrawnAtByPost_givenWithdrawnAuthor_willReturnLocalDateTime() {
        // given
        StatementRecordingDataProvider provider =
                StatementRecordingDataProvider.create(createLatestWithdrawnAtResult(testDateTime));
        CommentQueryJooqRepository repository = new CommentQueryJooqRepository(provider.createDslContext());

        // when & then
        assertThat(repository.findLatestAuthorWithdrawnAtByPost(testParentPostId.getValue())).contains(testDateTime);
        assertThat(provider.getOnlyRecordedStatement().bindings()).containsExactly(testParentPostId.getValue());
    }

    @Test
    @DisplayName("탈퇴한 댓글 저자가 없으면 빈 Optional 반환")
    void testFindLatestAuthorWithdrawnAtByPost_givenNoWithdrawnAuthor_willReturnEmptyOptional() {
        // given
        StatementRecordingDataProvider provider =
                StatementRecordingDataProvider.create(createLatestWithdrawnAtResult(null));
        CommentQueryJooqRepository repository = new CommentQueryJooqRepository(provider.createDslContext());

        // when & then
        assertThat(repository.findLatestAuthorWithdrawnAtByPost(testParentPostId.getValue())).isEmpty();
    }

    // MAX 집계는 탈퇴한 저자가 없어도 NULL 값을 가진 한 행을 반환한다
    private Result<Record1<LocalDateTime>> createLatestWithdrawnAtResult(LocalDateTime latestWithdrawnAt) {
        Field<LocalDateTime> max = DSL.field("max", LocalDateTime.class);
        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        Result<Record1<LocalDateTime>> result = dsl.newResult(max);
        result.add(dsl.newRecord(max).values(latestWithdrawnAt));
        return result;
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("댓글 저자의 탈퇴 여부 반환")
    void testIsCommentAuthorWithdrawn_givenCommentPath_willReturnBoolean(boolean isWithdrawn) {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createExistsResult(isWithdrawn));
        CommentQueryJooqRepository repository = new CommentQueryJooqRepository(provider.createDslContext());

        // when & then
        assertThat(repository.isCommentAuthorWithdrawn(testParentPostId.getValue(), testCommentPath.getValue())).isEqualTo(isWithdrawn);
        assertThat(provider.getOnlyRecordedStatement().sql()).contains("is_withdrawn = true");
        assertThat(provider.getOnlyRecordedStatement().bindings())
                .containsExactly(testParentPostId.getValue(), testCommentPath.getValue());
    }

    private Result<Record1<Boolean>> createExistsResult(boolean isExisted) {
        Field<Boolean> exists = DSL.field("exists", Boolean.class);
        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        Result<Record1<Boolean>> result = dsl.newResult(exists);
        result.add(dsl.newRecord(exists).values(isExisted));
        return result;
    }

    @Test
    @DisplayName("null인 조회자 식별자로 게시글의 댓글 조회 시 활동 수행")
    void testFindByPost_givenNullViewerId_willProcessAction() {
        // given
        List<String> capturedSql = new ArrayList<>();
        List<Object[]> capturedBindings = new ArrayList<>();
        MockDataProvider provider = ctx -> {
            capturedSql.add(ctx.sql().toLowerCase());
            capturedBindings.add(ctx.bindings());
            Result<Record> result = createCommentOfPostResult(testCommentPath.getValue());
            return new MockResult[] { new MockResult(result.size(), result) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        List<CommentOfPostReadModel> result = repository.findByPost(testParentPostId.getValue(), null);

        // then
        assertThat(result).hasSize(1);
        assertThat(capturedSql.getFirst()).doesNotContain("\"memb_uuid\" = ?");
        assertThat(capturedBindings.getFirst()).doesNotContainNull();
    }

    @Test
    @DisplayName("마지막 댓글 경로 없이 페이지 조회 시 CommentOfPostReadModel 목록 반환")
    void testFindByPostWithPage_givenNullLastPath_willReturnCommentOfPostReadModelList() {
        // given
        List<String> capturedSql = new ArrayList<>();
        List<Object[]> capturedBindings = new ArrayList<>();
        MockDataProvider provider = ctx -> {
            capturedSql.add(ctx.sql().toLowerCase());
            capturedBindings.add(ctx.bindings());
            Result<Record> result = createCommentOfPostResult(testCommentPath.getValue());
            return new MockResult[] { new MockResult(result.size(), result) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        List<CommentOfPostReadModel> result =
                repository.findByPost(testParentPostId.getValue(), null, testCommentPageSize.getValue(), testCommentViewerId.getValue());

        // then
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().path()).isEqualTo(testCommentPath.getValue());
        assertThat(capturedSql).hasSize(1);
        assertThat(capturedSql.getFirst()).contains("fetch next ? rows only");
        assertThat(capturedBindings.getFirst()).contains(testCommentPageSize.getValue() + 1L);
    }

    @Test
    @DisplayName("존재하지 않는 마지막 댓글 경로로 페이지 조회 시 빈 CommentOfPostReadModel 목록 반환")
    void testFindByPostWithPage_givenNonExistentLastPath_willReturnCommentOfPostReadModelList() {
        // given
        List<String> capturedSql = new ArrayList<>();
        MockDataProvider provider = ctx -> {
            capturedSql.add(ctx.sql().toLowerCase());
            return new MockResult[] { new MockResult(0, createSortKeyResult()) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        List<CommentOfPostReadModel> result =
                repository.findByPost(testParentPostId.getValue(), testCommentRootPath.getValue(), testCommentPageSize.getValue(), testCommentViewerId.getValue());

        // then
        assertThat(result).isEmpty();
        assertThat(capturedSql).hasSize(1);
    }

    @Test
    @DisplayName("존재하는 마지막 댓글 경로로 페이지 조회 시 CommentOfPostReadModel 목록 반환")
    void testFindByPostWithPage_givenExistentLastPath_willReturnCommentOfPostReadModelList() {
        // given
        List<String> capturedSql = new ArrayList<>();
        List<Object[]> capturedBindings = new ArrayList<>();
        MockDataProvider provider = ctx -> {
            capturedSql.add(ctx.sql().toLowerCase());
            capturedBindings.add(ctx.bindings());
            if (capturedSql.size() == 1) {
                Result<Record> sortKeyResult = createSortKeyResult();
                Record sortKeyRecord = DSL.using(SQLDialect.POSTGRES).newRecord(sortKeyResult.fields());
                sortKeyRecord.fromArray(1, null);
                sortKeyResult.add(sortKeyRecord);
                return new MockResult[] { new MockResult(1, sortKeyResult) };
            }
            Result<Record> result = createCommentOfPostResult(testCommentPath.getValue());
            return new MockResult[] { new MockResult(result.size(), result) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        List<CommentOfPostReadModel> result =
                repository.findByPost(testParentPostId.getValue(), testCommentRootPath.getValue(), testCommentPageSize.getValue(), testCommentViewerId.getValue());

        // then
        assertThat(result).hasSize(1);
        assertThat(result.getFirst().path()).isEqualTo(testCommentPath.getValue());
        assertThat(capturedSql).hasSize(2);
        assertThat(capturedBindings.getFirst()).contains(testParentPostId.getValue(), testCommentRootPath.getValue());
        assertThat(capturedSql.get(1)).contains("fetch next ? rows only");
        assertThat(capturedSql.get(1)).contains("\"path_2_depth_value\" is not null");
        assertThat(capturedBindings.get(1)).contains(1);
        assertThat(capturedBindings.get(1)).contains(testCommentPageSize.getValue() + 1L);
    }

    // column order must match CommentQueryJooqRepository#getCommentOfPostFields
    private Result<Record> createCommentOfPostResult(String commentPath) {
        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        Field<?>[] fields = {
                DSL.field("profile_image", String.class),
                DSL.field("nickname", String.class),
                DSL.field("is_withdrawn", Boolean.class),
                DSL.field("path", String.class),
                DSL.field("content", String.class),
                DSL.field("like_count", Integer.class),
                DSL.field("is_liked", Boolean.class),
                DSL.field("created_at", LocalDateTime.class),
                DSL.field("is_deleted_softly", Boolean.class),
                DSL.field("is_deleted_by_abuse_report", Boolean.class),
                DSL.field("is_chosen", Boolean.class),
                DSL.field("edited_at", LocalDateTime.class),
                DSL.field("reply_to_path", String.class),
                DSL.field("reply_to_comment_path", String.class),
                DSL.field("reply_to_nickname", String.class),
                DSL.field("reply_to_is_deleted_softly", Boolean.class),
                DSL.field("reply_to_is_deleted_by_abuse_report", Boolean.class),
                DSL.field("reply_to_is_withdrawn", Boolean.class)
        };
        Result<Record> result = dsl.newResult(fields);
        Record record = dsl.newRecord(fields);
        record.fromArray("profile.png", "nickname", false, commentPath,
                testCommentContent.getValue(), 3, true, testDateTime, false, false, true, testDateTime,
                testReplyToCommentPath.getValue(), testReplyToCommentPath.getValue(), "replyToNickname",
                false, false, false);
        result.add(record);
        return result;
    }

    // column order must match the sort-key select list in CommentQueryJooqRepository#findByPost (paged)
    private Result<Record> createSortKeyResult() {
        Field<?>[] fields = {
                DSL.field("path_1_depth_value", Integer.class),
                DSL.field("path_2_depth_value", Integer.class)
        };
        return DSL.using(SQLDialect.POSTGRES).newResult(fields);
    }

    @Test
    @DisplayName("답글 경로로 int 반환")
    void testFindMaximumSiblingPathOrder_givenReplyPath_willReturnInt() {
        // given
        List<String> capturedSql = new ArrayList<>();
        List<Object[]> capturedBindings = new ArrayList<>();
        MockDataProvider provider = ctx -> {
            capturedSql.add(ctx.sql().toLowerCase());
            capturedBindings.add(ctx.bindings());
            return new MockResult[] { createMaximumSiblingOrderResult(5) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        int result = repository.findMaximumSiblingPathOrder(testParentPostId.getValue(), testCommentPath.getValue());

        // then
        assertThat(result).isEqualTo(5);
        assertThat(capturedSql.getFirst()).contains("max(\"public\".\"comm_comment\".\"path_2_depth_value\")");
        assertThat(capturedSql.getFirst()).contains("\"path_1_depth_value\" = ?");
        assertThat(capturedBindings.getFirst()).contains(1);
    }

    @Test
    @DisplayName("루트 경로로 int 반환")
    void testFindMaximumSiblingPathOrder_givenRootPath_willReturnInt() {
        // given
        List<String> capturedSql = new ArrayList<>();
        MockDataProvider provider = ctx -> {
            capturedSql.add(ctx.sql().toLowerCase());
            return new MockResult[] { createMaximumSiblingOrderResult(12) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        int result = repository.findMaximumSiblingPathOrder(testParentPostId.getValue(), "3");

        // then
        assertThat(result).isEqualTo(12);
        assertThat(capturedSql.getFirst()).contains("max(\"public\".\"comm_comment\".\"path_1_depth_value\")");
        assertThat(capturedSql.getFirst()).contains("\"path_2_depth_value\" is null");
    }

    @Test
    @DisplayName("형제 댓글이 없는 답글 경로로 0 반환")
    void testFindMaximumSiblingPathOrder_givenReplyPathWithoutSiblings_willReturnZero() {
        // given
        MockDataProvider provider = ctx -> new MockResult[] { createMaximumSiblingOrderResult(null) };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        int result = repository.findMaximumSiblingPathOrder(testParentPostId.getValue(), testCommentPath.getValue());

        // then
        assertThat(result).isEqualTo(0);
    }

    @Test
    @DisplayName("형제 댓글이 없는 루트 경로로 0 반환")
    void testFindMaximumSiblingPathOrder_givenRootPathWithoutSiblings_willReturnZero() {
        // given
        List<String> capturedSql = new ArrayList<>();
        MockDataProvider provider = ctx -> {
            capturedSql.add(ctx.sql().toLowerCase());
            return new MockResult[] { createMaximumSiblingOrderResult(null) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        int result = repository.findMaximumSiblingPathOrder(testParentPostId.getValue(), "3");

        // then
        assertThat(result).isEqualTo(0);
        assertThat(capturedSql.getFirst()).contains("max(\"public\".\"comm_comment\".\"path_1_depth_value\")");
        assertThat(capturedSql.getFirst()).contains("\"path_2_depth_value\" is null");
    }

    // MAX 집계는 형제가 없어도 NULL 값을 가진 한 행을 반환한다
    private MockResult createMaximumSiblingOrderResult(Integer maximumOrder) {
        Field<Integer> max = DSL.field("max", Integer.class);
        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        Result<Record1<Integer>> result = dsl.newResult(max);
        result.add(dsl.newRecord(max).values(maximumOrder));
        return new MockResult(1, result);
    }

    @Test
    @DisplayName("작성자로 PageImpl 반환")
    void testFindByAuthor_givenAuthorWithComments_willReturnPageImpl() {
        // given: 첫 번째 쿼리는 전체 댓글 수, 두 번째 쿼리는 댓글 목록을 조회한다
        List<String> capturedSql = new ArrayList<>();
        List<Object[]> capturedBindings = new ArrayList<>();
        MockDataProvider provider = ctx -> {
            capturedSql.add(ctx.sql().toLowerCase());
            capturedBindings.add(ctx.bindings());
            DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
            if (capturedSql.size() == 1) {
                Field<Integer> count = DSL.field("count", Integer.class);
                Result<Record1<Integer>> result = dsl.newResult(count);
                result.add(dsl.newRecord(count).values(3));
                return new MockResult[] { new MockResult(1, result) };
            }
            Result<Record> result = createCommentOfAuthorResult();
            return new MockResult[] { new MockResult(result.size(), result) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        PageImpl<CommentOfAuthorReadModel> result =
                repository.findByAuthor(testCommentAuthorId.getValue(), PageRequest.of(1, 1));

        // then
        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getContent()).hasSize(1);
        CommentOfAuthorReadModel readModel = result.getContent().getFirst();
        assertThat(readModel.content()).isEqualTo(testCommentContent.getValue());
        assertThat(readModel.createdAt()).isEqualTo(testDateTime.withNano(0));
        assertThat(readModel.postTitle()).isEqualTo("postTitle");
        assertThat(readModel.postId()).isEqualTo(testParentPostId.getValue());
        assertThat(readModel.isLiked()).isTrue();
        assertThat(readModel.totalCommentsOfPost()).isEqualTo(4);

        assertThat(capturedSql).hasSize(2);
        assertThat(capturedBindings.getFirst()).contains(testCommentAuthorId.getValue());
        assertThat(capturedSql.getFirst())
                .contains("\"comm_comment\".\"is_deleted_softly\" = false")
                .contains("\"comm_comment\".\"is_deleted_by_abuse_report\" = false")
                .contains("\"comm_post\".\"is_deleted_softly\" = false");
        assertThat(capturedBindings.get(1)).contains(testCommentAuthorId.getValue());
        // 작성자 댓글 목록만 삭제된 댓글을 제외하고, 게시글 댓글 수 서브쿼리는 삭제된 댓글을 포함한다
        assertThat(capturedSql.get(1)).containsOnlyOnce("\"comm_comment\".\"is_deleted_softly\" = false")
                .containsOnlyOnce("\"comm_comment\".\"is_deleted_by_abuse_report\" = false")
                .containsOnlyOnce("\"comm_post\".\"is_deleted_softly\" = false");
        assertThat(capturedSql.get(1)).contains("offset ? rows fetch next ? rows only");
    }

    @Test
    @DisplayName("전체 댓글 수 조회 결과가 없는 경우 PageImpl 반환")
    void testFindByAuthor_givenNoCountRecord_willReturnPageImpl() {
        // given
        List<String> capturedSql = new ArrayList<>();
        MockDataProvider provider = ctx -> {
            capturedSql.add(ctx.sql().toLowerCase());
            Field<Integer> count = DSL.field("count", Integer.class);
            return new MockResult[] { new MockResult(0, DSL.using(SQLDialect.POSTGRES).newResult(count)) };
        };
        CommentQueryJooqRepository repository = createRepository(provider);

        // when
        PageImpl<CommentOfAuthorReadModel> result =
                repository.findByAuthor(testCommentAuthorId.getValue(), PageRequest.of(0, 5));

        // then
        assertThat(result.getTotalElements()).isEqualTo(0);
        assertThat(result.getContent()).isEmpty();
        assertThat(capturedSql).hasSize(1);
    }

    // 컬럼 순서는 CommentQueryJooqRepository#findByAuthor의 목록 조회 select 순서와 일치해야 한다
    private Result<Record> createCommentOfAuthorResult() {
        DSLContext dsl = DSL.using(SQLDialect.POSTGRES);
        Field<?>[] fields = {
                DSL.field("content", String.class),
                DSL.field("created_at", LocalDateTime.class),
                DSL.field("title", String.class),
                DSL.field("ulid", String.class),
                DSL.field("is_liked", Boolean.class),
                DSL.field("total_comments_of_post", Integer.class)
        };
        Result<Record> result = dsl.newResult(fields);
        Record record = dsl.newRecord(fields);
        record.fromArray(testCommentContent.getValue(), testDateTime, "postTitle", testParentPostId.getValue(), true, 4);
        result.add(record);
        return result;
    }
}
