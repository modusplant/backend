package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.member.common.constant.MemberProfileConstant.MEMBER_PROFILE_BASIC_USER_IMAGE_PATH;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID_ARRAY;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;

class MemberJooqRepositoryTest {
    private static final String MEMBER_UUID_LITERAL = "cast('" + MEMBER_BASIC_USER_UUID + "' as uuid)";
    private static final String TEST_PLANT_INFO_PHOTO_PATH = "plant-info/photo_0.jpg";
    private static final String TEST_PLANT_RECORD_VIDEO_KEY = "plant-record/video_0.mp4";
    private static final String TEST_PLANT_RECORD_THUMBNAIL_KEY = "plant-record/thumbnail_0.jpg";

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
    @DisplayName("회원의 식별자로 식물 정보 사진 경로의 List 반환")
    void testGetPlantInfoPhotoPathsByMemberId_givenMemberId_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createResult(new Object[][]{{TEST_PLANT_INFO_PHOTO_PATH}}));
        MemberJooqRepository repository = createRepository(provider);

        // when
        List<String> result = repository.getPlantInfoPhotoPathsByMemberId(MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).containsExactly(TEST_PLANT_INFO_PHOTO_PATH);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).isEqualTo("select plant_info_photo.file_path from plant_info_photo "
                + "join plant_info on plant_info_photo.plant_info_id = plant_info.id "
                + "where plant_info.member_uuid = cast(? as uuid)");
        assertThat(statement.bindings()).containsExactly(MEMBER_BASIC_USER_UUID);
    }

    @Test
    @DisplayName("회원의 식별자로 영상 키와 썸네일 키를 펼친 List 반환")
    void testGetPlantRecordFileKeysByMemberId_givenMemberId_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(
                createResult(new Object[][]{{TEST_PLANT_RECORD_VIDEO_KEY, TEST_PLANT_RECORD_THUMBNAIL_KEY}}));
        MemberJooqRepository repository = createRepository(provider);

        // when
        List<String> result = repository.getPlantRecordFileKeysByMemberId(MEMBER_BASIC_USER_UUID);

        // then
        assertThat(result).containsExactly(TEST_PLANT_RECORD_VIDEO_KEY, TEST_PLANT_RECORD_THUMBNAIL_KEY);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).isEqualTo("select plant_record.video_key, plant_record.thumbnail_key "
                + "from plant_record where plant_record.auth_memb_uuid = cast(? as uuid)");
        assertThat(statement.bindings()).containsExactly(MEMBER_BASIC_USER_UUID);
    }

    @Test
    @DisplayName("회원의 식별자와 게시글의 식별자 배열로 알림 삭제 활동 수행")
    void testDeleteNotificationsByMemberIdAndPostUlids_givenMemberIdAndPostUlids_willDeleteNotifications() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create();
        MemberJooqRepository repository = createRepository(provider);

        // when
        repository.deleteNotificationsByMemberIdAndPostUlids(MEMBER_BASIC_USER_UUID, TEST_POST_ULID_ARRAY);

        // then
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).isEqualTo("delete from comm_notification "
                + "where (comm_notification.actor_id = cast(? as uuid) or comm_notification.recipient_id = cast(? as uuid) "
                + "or comm_notification.post_ulid = any (cast(? as varchar[])) "
                + "or (comm_notification.post_ulid, comm_notification.comment_path) in "
                + "(select comm_comment.post_ulid, comm_comment.path from comm_comment "
                + "where comm_comment.auth_memb_uuid = cast(? as uuid)))");
        assertThat(statement.bindings()).containsExactly(MEMBER_BASIC_USER_UUID, MEMBER_BASIC_USER_UUID,
                "{\"" + TEST_POST_ULID + "\"}", MEMBER_BASIC_USER_UUID);
    }

    @Test
    @DisplayName("회원의 식별자로 보관 및 보고 레코드의 회원 식별자 제거 활동 수행")
    void testUpdateMemberIdToNullByMemberId_givenMemberId_willUpdateMemberIdToNull() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create();
        MemberJooqRepository repository = createRepository(provider);

        // when
        repository.updateMemberIdToNullByMemberId(MEMBER_BASIC_USER_UUID);

        // then
        List<String> statements = provider.getRecordedStatements().stream().map(RecordedStatement::sql).toList();
        assertThat(statements).hasSize(4);
        assertThat(statements.get(0))
                .startsWith("update comm_post_archive set auth_memb_uuid = cast(null as uuid), updated_at = timestamp '")
                .endsWith("' where comm_post_archive.auth_memb_uuid = " + MEMBER_UUID_LITERAL);
        assertThat(statements.get(1))
                .startsWith("update comm_comment_archive set auth_memb_uuid = cast(null as uuid), updated_at = timestamp '")
                .endsWith("' where comm_comment_archive.auth_memb_uuid = " + MEMBER_UUID_LITERAL);
        assertThat(statements.get(2)).isEqualTo("update prop_bug_rep set memb_uuid = cast(null as uuid) "
                + "where prop_bug_rep.memb_uuid = " + MEMBER_UUID_LITERAL);
        assertThat(statements.get(3)).isEqualTo("update prop_bug_rep_archive set memb_uuid = cast(null as uuid) "
                + "where prop_bug_rep_archive.memb_uuid = " + MEMBER_UUID_LITERAL);
    }

    @Test
    @DisplayName("회원의 식별자로 게시글과 댓글을 제외한 회원 관련 레코드 삭제 활동 수행")
    void testDeleteMemberRelatedRecordsExceptOfPostAndCommentByMemberId_givenMemberId_willDeleteMemberRelatedRecords() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create();
        MemberJooqRepository repository = createRepository(provider);

        // when
        repository.deleteMemberRelatedRecordsExceptOfPostAndCommentByMemberId(MEMBER_BASIC_USER_UUID);

        // then
        assertThat(provider.getRecordedStatements()).extracting(RecordedStatement::sql).containsExactly(
                createDeleteStatement("refresh_token", "memb_uuid"),
                createDeleteStatement("comm_post_like", "memb_uuid"),
                createDeleteStatement("comm_comment_like", "memb_uuid"),
                createDeleteStatement("comm_post_bookmark", "memb_uuid"),
                createDeleteStatement("comm_post_abu_rep", "memb_uuid"),
                createDeleteStatement("comm_comment_abu_rep", "memb_uuid"),
                createDeleteStatement("site_member_prof", "uuid"),
                createDeleteStatement("site_member_term", "uuid"),
                createDeleteStatement("site_member_auth", "uuid"),
                createDeleteStatement("site_member", "uuid"),
                createDeleteStatement("fcm_token", "memb_uuid"),
                createDeleteStatement("plant_space", "member_uuid"),
                createDeleteStatement("plant_info", "member_uuid"),
                createDeleteStatement("plant_record", "auth_memb_uuid"));
    }

    private MemberJooqRepository createRepository(StatementRecordingDataProvider provider) {
        return new MemberJooqRepository(provider.createDslContext());
    }

    private String createDeleteStatement(String table, String memberUuidColumn) {
        return "delete from %1$s where %1$s.%2$s = %3$s".formatted(table, memberUuidColumn, MEMBER_UUID_LITERAL);
    }
}
