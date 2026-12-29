package kr.modusplant.domains.post.framework.outbound.jooq.repository;

import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;

class PostJooqRepositoryTest {
    @Test
    @DisplayName("회원의 삭제되지 않은 임시저장 게시글만 소프트 삭제하는 활동 수행")
    void testMarkDraftsAsDeletedSoftlyByMemberId_givenMemberId_willProcessAction() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createResult());
        PostJooqRepository repository = new PostJooqRepository(provider.createDslContext());

        // when
        repository.markDraftsAsDeletedSoftlyByMemberId(MEMBER_BASIC_USER_UUID);

        // then
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).isEqualTo("update comm_post set is_deleted_softly = ?, "
                + "updated_at = cast(? as timestamp(6)), ver = (comm_post.ver + ?) "
                + "where (comm_post.auth_memb_uuid = cast(? as uuid) and comm_post.is_published = false "
                + "and comm_post.is_deleted_softly = false)");
        assertThat(statement.bindings()).hasSize(4).startsWith(true).endsWith(1, MEMBER_BASIC_USER_UUID);
    }
}
