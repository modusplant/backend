package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.util.List;
import java.util.stream.Stream;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID_ARRAY;
import static org.assertj.core.api.Assertions.assertThat;

class ActivitySubjectPostJooqRepositoryTest {
    private static final String POST_ULID_ARRAY_BINDING = "{\"" + TEST_POST_ULID + "\"}";

    private final StatementRecordingDataProvider provider = StatementRecordingDataProvider.create();
    private final ActivitySubjectPostJooqRepository repository =
            new ActivitySubjectPostJooqRepository(provider.createDslContext());

    @Test
    @DisplayName("게시글의 식별자 배열로 게시글 보관 활동 수행")
    void testArchiveAllByPostUlids_givenPostUlids_willArchivePosts() {
        // when
        repository.archiveAllByPostUlids(TEST_POST_ULID_ARRAY);

        // then
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).isEqualTo("insert into comm_post_archive "
                + "(ulid, pri_cate_id, seco_cate_id, auth_memb_uuid, title, content_text, created_at, archived_at, "
                + "updated_at, published_at, edited_at) "
                + "select comm_post.ulid, comm_post.pri_cate_id, comm_post.seco_cate_id, comm_post.auth_memb_uuid, "
                + "comm_post.title, comm_post.content_text, comm_post.created_at, cast(? as timestamp), "
                + "comm_post.updated_at, comm_post.published_at, comm_post.edited_at from comm_post "
                + "where comm_post.ulid = any (cast(? as varchar[]))");
        assertThat(statement.bindings()).hasSize(2);
        assertThat(statement.bindings().getFirst()).isInstanceOf(Timestamp.class);
        assertThat(statement.bindings().getLast()).isEqualTo(POST_ULID_ARRAY_BINDING);
    }

    @Test
    @DisplayName("게시글의 식별자 배열로 연관된 레코드 삭제 활동 수행")
    void testDeleteRelatedRecordsByPostUlids_givenPostUlids_willDeleteRelatedRecords() {
        // when
        repository.deleteRelatedRecordsByPostUlids(TEST_POST_ULID_ARRAY);

        // then
        List<String> expectedStatements = Stream.of("comm_post_like", "comm_post_bookmark", "comm_post_abu_rep",
                        "comm_post_abuse_report_dashboard", "comm_post_auto_abu_rep")
                .map(table -> "delete from %1$s where %1$s.post_ulid = any (cast('%2$s' as varchar[]))"
                        .formatted(table, POST_ULID_ARRAY_BINDING))
                .toList();
        assertThat(provider.getRecordedStatements()).extracting(RecordedStatement::sql)
                .containsExactlyElementsOf(expectedStatements);
    }

    @Test
    @DisplayName("회원의 식별자로 게시글 삭제 활동 수행")
    void testDeleteAllByMemberId_givenMemberId_willDeletePosts() {
        // when
        repository.deleteAllByMemberId(MEMBER_BASIC_USER_UUID);

        // then
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .isEqualTo("delete from comm_post where comm_post.auth_memb_uuid = cast(? as uuid)");
        assertThat(statement.bindings()).containsExactly(MEMBER_BASIC_USER_UUID);
    }

    @Test
    @DisplayName("회원이 좋아요한 게시글의 좋아요 수 감소 활동 수행")
    void testDecreaseLikeCountOfPostsLikedByMemberId_givenMemberId_willDecreaseLikeCount() {
        // when
        repository.decreaseLikeCountOfPostsLikedByMemberId(MEMBER_BASIC_USER_UUID);

        // then
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .startsWith("update comm_post set like_count = (comm_post.like_count - ?), updated_at = ")
                .contains("ver = (coalesce(comm_post.ver, ?) + ?)")
                .endsWith("where (comm_post.ulid in (select comm_post_like.post_ulid from comm_post_like "
                        + "where comm_post_like.memb_uuid = cast(? as uuid)) and comm_post.like_count > ?)");
        assertThat(statement.bindings()).hasSize(6);
        assertThat(statement.bindings().get(0)).isEqualTo(1);
        assertThat(statement.bindings().get(1)).isInstanceOf(Timestamp.class);
        assertThat(statement.bindings().subList(2, 6)).containsExactly(0, 1, MEMBER_BASIC_USER_UUID, 0);
    }
}
