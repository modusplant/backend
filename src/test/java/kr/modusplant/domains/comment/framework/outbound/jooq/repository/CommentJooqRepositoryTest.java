package kr.modusplant.domains.comment.framework.outbound.jooq.repository;

import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;

class CommentJooqRepositoryTest {
    @Test
    @DisplayName("게시글의 소프트 삭제되지 않은 댓글만 updatedAt과 함께 소프트 삭제하는 활동 수행")
    void testMarkCommentsAsDeletedSoftlyByPostUlid_givenPostUlid_willProcessAction() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createResult());
        CommentJooqRepository repository = new CommentJooqRepository(provider.createDslContext());

        // when
        repository.markCommentsAsDeletedSoftlyByPostUlid(TEST_POST_ULID);

        // then
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).isEqualTo("update comm_comment set is_deleted_softly = ?, "
                + "updated_at = cast(? as timestamp(6)), ver = (comm_comment.ver + ?) "
                + "where (comm_comment.post_ulid = ? and comm_comment.is_deleted_softly = false)");
        assertThat(statement.bindings()).hasSize(4).doesNotContainNull().startsWith(true).endsWith(1, TEST_POST_ULID);
    }
}
