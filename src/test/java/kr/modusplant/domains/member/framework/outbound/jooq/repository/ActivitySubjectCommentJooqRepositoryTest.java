package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID_ARRAY;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;

class ActivitySubjectCommentJooqRepositoryTest {
    private static final String POST_ULID_ARRAY_BINDING = "{\"" + TEST_POST_ULID + "\"}";

    @Test
    @DisplayName("회원의 식별자로 채택된 댓글 경로의 Map 반환")
    void testGetChosenCommentPathsByMemberId_givenMemberId_willReturnMap() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createResult(new Object[][]{{TEST_POST_ULID, TEST_COMMENT_PATH}}));
        ActivitySubjectCommentJooqRepository repository = createRepository(provider);

        // when
        Map<String, String> result = repository.getChosenCommentPathsByMemberId(MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).containsExactly(Map.entry(TEST_POST_ULID, TEST_COMMENT_PATH));
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .endsWith("where (comm_comment.auth_memb_uuid = cast(? as uuid) and comm_comment.is_chosen = true)");
        assertThat(statement.bindings()).containsExactly(MEMBER_BASIC_USER_UUID);
    }

    @Test
    @DisplayName("회원이 좋아요한 댓글의 좋아요 수 감소 활동 수행")
    void testDecreaseLikeCountOfCommentsLikedByMemberId_givenMemberId_willDecreaseLikeCount() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create();
        ActivitySubjectCommentJooqRepository repository = createRepository(provider);

        // when
        repository.decreaseLikeCountOfCommentsLikedByMemberId(MEMBER_BASIC_USER_UUID);

        // then
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .startsWith("update comm_comment set like_count = (comm_comment.like_count - ?), updated_at = ")
                .endsWith("where ((comm_comment.post_ulid, comm_comment.path) in "
                        + "(select comm_comment_like.post_ulid, comm_comment_like.path from comm_comment_like "
                        + "where comm_comment_like.memb_uuid = cast(? as uuid)) and comm_comment.like_count > ?)");
        assertThat(statement.bindings()).hasSize(4);
        assertThat(statement.bindings().get(0)).isEqualTo(1);
        assertThat(statement.bindings().get(1)).isInstanceOf(Timestamp.class);
        assertThat(statement.bindings().subList(2, 4)).containsExactly(MEMBER_BASIC_USER_UUID, 0);
    }

    @Test
    @DisplayName("회원의 댓글과 발행된 게시글의 댓글 보관 활동 수행")
    void testArchiveAllByMemberIdAndPostUlids_givenMemberIdAndPostUlids_willArchiveComments() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create();
        ActivitySubjectCommentJooqRepository repository = createRepository(provider);

        // when
        repository.archiveAllByMemberIdAndPostUlids(MEMBER_BASIC_USER_UUID, TEST_POST_ULID_ARRAY);

        // then
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).isEqualTo("insert into comm_comment_archive "
                + "(path, post_ulid, auth_memb_uuid, content, is_deleted, is_chosen, created_at, updated_at, edited_at, archived_at) "
                + "select comm_comment.path, comm_comment.post_ulid, comm_comment.auth_memb_uuid, comm_comment.content, "
                + "comm_comment.is_deleted, comm_comment.is_chosen, comm_comment.created_at, comm_comment.updated_at, "
                + "comm_comment.edited_at, cast(? as timestamp) from comm_comment "
                + "where (comm_comment.auth_memb_uuid = cast(? as uuid) or comm_comment.post_ulid = any (cast(? as varchar[])))");
        assertThat(statement.bindings()).hasSize(3);
        assertThat(statement.bindings().getFirst()).isInstanceOf(Timestamp.class);
        assertThat(statement.bindings().subList(1, 3)).containsExactly(MEMBER_BASIC_USER_UUID, POST_ULID_ARRAY_BINDING);
    }

    @Test
    @DisplayName("회원의 댓글과 발행된 게시글의 댓글에 연관된 레코드 삭제 활동 수행")
    void testDeleteRelatedRecordsByMemberIdAndPostUlids_givenMemberIdAndPostUlids_willDeleteRelatedRecords() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create();
        ActivitySubjectCommentJooqRepository repository = createRepository(provider);

        // when
        repository.deleteRelatedRecordsByMemberIdAndPostUlids(MEMBER_BASIC_USER_UUID, TEST_POST_ULID_ARRAY);

        // then
        List<String> expectedStatements = Stream.of("comm_comment_like", "comm_comment_abu_rep",
                        "comm_comment_abuse_report_dashboard", "comm_comment_auto_abu_rep")
                .map(table -> ("delete from %1$s where (%1$s.post_ulid = any (cast('%2$s' as varchar[])) "
                        + "or (%1$s.post_ulid, %1$s.path) in (select comm_comment.post_ulid, comm_comment.path "
                        + "from comm_comment where comm_comment.auth_memb_uuid = cast('%3$s' as uuid)))")
                        .formatted(table, POST_ULID_ARRAY_BINDING, MEMBER_BASIC_USER_UUID))
                .toList();
        assertThat(provider.getRecordedStatements()).extracting(RecordedStatement::sql)
                .containsExactlyElementsOf(expectedStatements);
    }

    @Test
    @DisplayName("회원의 댓글과 발행된 게시글의 댓글 삭제 활동 수행")
    void testDeleteAllByMemberIdAndPostUlids_givenMemberIdAndPostUlids_willDeleteComments() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create();
        ActivitySubjectCommentJooqRepository repository = createRepository(provider);

        // when
        repository.deleteAllByMemberIdAndPostUlids(MEMBER_BASIC_USER_UUID, TEST_POST_ULID_ARRAY);

        // then
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).isEqualTo("delete from comm_comment "
                + "where (comm_comment.auth_memb_uuid = cast(? as uuid) or comm_comment.post_ulid = any (cast(? as varchar[])))");
        assertThat(statement.bindings()).containsExactly(MEMBER_BASIC_USER_UUID, POST_ULID_ARRAY_BINDING);
    }

    private ActivitySubjectCommentJooqRepository createRepository(StatementRecordingDataProvider provider) {
        return new ActivitySubjectCommentJooqRepository(provider.createDslContext());
    }
}
