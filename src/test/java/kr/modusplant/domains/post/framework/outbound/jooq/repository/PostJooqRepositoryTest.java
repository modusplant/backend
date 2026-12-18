package kr.modusplant.domains.post.framework.outbound.jooq.repository;

import kr.modusplant.domains.post.framework.outbound.jooq.record.PostIsPublishedAndContentRecord;
import kr.modusplant.shared.library.jackson.JacksonConfig;
import kr.modusplant.shared.library.jackson.ObjectMapperHolder;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.jooq.JSONB;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.*;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;

class PostJooqRepositoryTest {
    @SuppressWarnings("unused")
    private final ObjectMapperHolder objectMapperHolder = new ObjectMapperHolder(JacksonConfig.objectMapper());

    @Test
    @DisplayName("회원의 식별자로 List 반환")
    void testGetPostIsPublishedAndContentsByMemberId_givenMemberId_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createResult(new Object[][]{
                {TEST_POST_ULID, true, JSONB.valueOf(TEST_POST_CONTENT)},
                {TEST_POST_ULID2, false, null}}));
        PostJooqRepository repository = new PostJooqRepository(provider.createDslContext());

        // when
        List<PostIsPublishedAndContentRecord> result =
                repository.getPostIsPublishedAndContentsByMemberId(MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).containsExactly(
                new PostIsPublishedAndContentRecord(TEST_POST_ULID, true, TEST_POST_CONTENT_JSON_NODE),
                new PostIsPublishedAndContentRecord(TEST_POST_ULID2, false, null));
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).isEqualTo("select comm_post.ulid, comm_post.is_published, comm_post.content "
                + "from comm_post where comm_post.auth_memb_uuid = cast(? as uuid)");
        assertThat(statement.bindings()).containsExactly(MEMBER_BASIC_USER_UUID);
    }
}
