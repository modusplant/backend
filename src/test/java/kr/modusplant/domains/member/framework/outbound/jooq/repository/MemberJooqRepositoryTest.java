package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.member.common.constant.MemberProfileConstant.MEMBER_PROFILE_BASIC_USER_IMAGE_PATH;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;

class MemberJooqRepositoryTest {
    private static final String MEMBER_UUID_LITERAL = "cast('" + MEMBER_BASIC_USER_UUID + "' as uuid)";

    @Test
    @DisplayName("회원의 식별자로 프로필 이미지 경로 String 반환")
    void testGetProfileImagePathByMemberId_givenMemberId_willReturnString() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createResult(new Object[][]{{MEMBER_PROFILE_BASIC_USER_IMAGE_PATH}}));
        MemberJooqRepository repository = createRepository(provider);

        // when
        String result = repository.getProfileImagePathByMemberId(MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).isEqualTo(MEMBER_PROFILE_BASIC_USER_IMAGE_PATH);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).isEqualTo("select site_member_prof.image_path from site_member_prof "
                + "where site_member_prof.uuid = cast(? as uuid)");
        assertThat(statement.bindings()).containsExactly(MEMBER_BASIC_USER_UUID);
    }

    @Test
    @DisplayName("회원의 식별자로 회원의 개인 레코드 삭제 활동 수행")
    void testDeletePersonalRecordsByMemberId_givenMemberId_willDeletePersonalRecords() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create();
        MemberJooqRepository repository = createRepository(provider);

        // when
        repository.deletePersonalRecordsByMemberId(MEMBER_BASIC_USER_UUID);

        // then
        assertThat(provider.getRecordedStatements()).extracting(RecordedStatement::sql).containsExactly(
                createDeleteStatement("refresh_token", "memb_uuid"),
                createDeleteStatement("fcm_token", "memb_uuid"),
                createDeleteStatement("comm_notification", "recipient_id"),
                createDeleteStatement("comm_post_bookmark", "memb_uuid"),
                createDeleteStatement("site_member_prof", "uuid"),
                createDeleteStatement("site_member_auth", "uuid"));
    }

    @Test
    @DisplayName("회원의 식별자로 회원이 행위자인 알림의 닉네임을 null로 변경")
    void testClearNotificationActorNicknameByMemberId_givenMemberId_willSetActorNicknameToNull() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create();
        MemberJooqRepository repository = createRepository(provider);

        // when
        repository.clearNotificationActorNicknameByMemberId(MEMBER_BASIC_USER_UUID);

        // then
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).isEqualTo("update comm_notification set actor_nickname = ? "
                + "where comm_notification.actor_id = cast(? as uuid)");
        assertThat(statement.bindings()).containsExactly(null, MEMBER_BASIC_USER_UUID);
    }

    private MemberJooqRepository createRepository(StatementRecordingDataProvider provider) {
        return new MemberJooqRepository(provider.createDslContext());
    }

    private String createDeleteStatement(String table, String memberUuidColumn) {
        return "delete from %1$s where %1$s.%2$s = %3$s".formatted(table, memberUuidColumn, MEMBER_UUID_LITERAL);
    }
}
