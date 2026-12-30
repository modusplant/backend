package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import kr.modusplant.domains.comment.domain.enums.CommentDeletionType;
import kr.modusplant.domains.member.common.util.usecase.model.read.CommentAbuseReportDashboardReadModelTestUtils;
import kr.modusplant.domains.member.domain.enums.AbuseReportStatus;
import kr.modusplant.domains.member.usecase.model.read.CommentAbuseReportDashboardReadModel;
import kr.modusplant.domains.post.domain.enums.PostDeletionType;
import kr.modusplant.shared.enums.BooleanWithUnknown;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.jooq.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.member.common.constant.ReportConstant.TEST_REPORT_SIZE;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.shared.constant.DisplayNickname.WITHDRAWN_MEMBER_DISPLAY_NICKNAME;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;

class CommentAbuseReportDashboardJooqRepositoryTest implements CommentAbuseReportDashboardReadModelTestUtils {
    private static final String ORDER_AND_LIMIT = " order by comm_comment_abuse_report_dashboard.post_ulid desc, "
            + "comm_comment_abuse_report_dashboard.path desc fetch next ? rows only";
    private static final Object[] STATUS_VALUE_BINDINGS = {
            AbuseReportStatus.UNCHECKED.name(), AbuseReportStatus.UNCHECKED.getValue(),
            AbuseReportStatus.DISMISSED.name(), AbuseReportStatus.DISMISSED.getValue(),
            AbuseReportStatus.BLINDED.getValue()};

    @Test
    @DisplayName("상태와 커서로 List 반환")
    void testGetReadModelsByPageSizeAndStatusAndCursor_givenStatusAndCursor_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createReadModelResult());
        CommentAbuseReportDashboardJooqRepository repository = createRepository(provider);

        // when
        List<CommentAbuseReportDashboardReadModel> result = repository.getReadModelsByPageSizeAndStatusAndCursor(
                TEST_REPORT_SIZE, AbuseReportStatus.UNCHECKED.name(), TEST_POST_ULID, TEST_COMMENT_PATH);

        // then
        assertThat(result).isEqualTo(testCommentAbuseReportDashboardReadModelList);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .contains("(comm_comment.is_deleted_softly = true or comm_comment.is_deleted_by_abuse_report = true)")
                .endsWith("from comm_comment_abuse_report_dashboard "
                + "left outer join comm_post on comm_comment_abuse_report_dashboard.post_ulid = comm_post.ulid "
                + "left outer join comm_comment on (comm_comment_abuse_report_dashboard.post_ulid = comm_comment.post_ulid "
                + "and comm_comment_abuse_report_dashboard.path = comm_comment.path) "
                + "left outer join site_member on comm_comment.auth_memb_uuid = site_member.uuid "
                + "where ((comm_comment_abuse_report_dashboard.post_ulid < ? "
                + "or (comm_comment_abuse_report_dashboard.post_ulid = ? and comm_comment_abuse_report_dashboard.path < ?)) "
                + "and comm_comment_abuse_report_dashboard.status = ?)" + ORDER_AND_LIMIT);
        assertThat(statement.bindings()).startsWith(STATUS_VALUE_BINDINGS).endsWith(
                TEST_POST_ULID, TEST_POST_ULID, TEST_COMMENT_PATH, AbuseReportStatus.UNCHECKED.name(), TEST_REPORT_SIZE + 1L);
    }

    @Test
    @DisplayName("상태 없이 불완전한 커서로 조건 없는 List 반환")
    void testGetReadModelsByPageSizeAndStatusAndCursor_givenNullStatusAndIncompleteCursor_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createReadModelResult());
        CommentAbuseReportDashboardJooqRepository repository = createRepository(provider);

        // when
        List<CommentAbuseReportDashboardReadModel> result =
                repository.getReadModelsByPageSizeAndStatusAndCursor(TEST_REPORT_SIZE, null, TEST_POST_ULID, null);

        // then
        assertThat(result).isEqualTo(testCommentAbuseReportDashboardReadModelList);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).doesNotContain(" where ").endsWith(ORDER_AND_LIMIT);
        assertThat(statement.bindings()).hasSize(STATUS_VALUE_BINDINGS.length + 1).endsWith(TEST_REPORT_SIZE + 1L);
    }

    @ParameterizedTest
    @CsvSource({"true, false, SOFT", "false, true, ABUSE_REPORT", "true, true, SOFT"})
    @DisplayName("삭제된 게시글과 댓글의 신고 조회 시 삭제 여부와 유형을 담은 List 반환")
    void testGetReadModelsByPageSizeAndStatusAndCursor_givenDeletedPostAndDeletedComment_willReturnList(
            boolean isDeletedSoftly, boolean isDeletedByAbuseReport, CommentDeletionType deletionType) {
        // given
        CommentAbuseReportDashboardJooqRepository repository = createRepository(StatementRecordingDataProvider.create(
                createReadModelResult(true, true, isDeletedSoftly, isDeletedByAbuseReport, false)));

        // when
        List<CommentAbuseReportDashboardReadModel> result =
                repository.getReadModelsByPageSizeAndStatusAndCursor(TEST_REPORT_SIZE, null, null, null);

        // then
        assertThat(result).singleElement().satisfies(readModel -> {
            assertThat(readModel.isPostDeleted()).isEqualTo(BooleanWithUnknown.TRUE.getValue());
            assertThat(readModel.postDeletionType()).isEqualTo(PostDeletionType.SOFT);
            assertThat(readModel.isDeleted()).isEqualTo(BooleanWithUnknown.TRUE.getValue());
            assertThat(readModel.deletionType()).isEqualTo(deletionType);
        });
    }

    @Test
    @DisplayName("게시글과 댓글이 없는 신고 조회 시 삭제 여부와 탈퇴 여부를 알 수 없는 List 반환")
    void testGetReadModelsByPageSizeAndStatusAndCursor_givenReportWithoutPostAndComment_willReturnList() {
        // given
        CommentAbuseReportDashboardJooqRepository repository = createRepository(StatementRecordingDataProvider.create(
                createReadModelResult(null, null, null, null, null)));

        // when
        List<CommentAbuseReportDashboardReadModel> result =
                repository.getReadModelsByPageSizeAndStatusAndCursor(TEST_REPORT_SIZE, null, null, null);

        // then
        assertThat(result).singleElement().satisfies(readModel -> {
            assertThat(readModel.isPostDeleted()).isEqualTo(BooleanWithUnknown.UNKNOWN.getValue());
            assertThat(readModel.postDeletionType()).isNull();
            assertThat(readModel.isDeleted()).isEqualTo(BooleanWithUnknown.UNKNOWN.getValue());
            assertThat(readModel.deletionType()).isNull();
            assertThat(readModel.isWithdrawn()).isEqualTo(BooleanWithUnknown.UNKNOWN.getValue());
        });
    }

    @Test
    @DisplayName("탈퇴한 회원의 댓글에 대한 신고 조회 시 닉네임이 대체된 List 반환")
    void testGetReadModelsByPageSizeAndStatusAndCursor_givenWithdrawnMember_willReturnList() {
        // given
        CommentAbuseReportDashboardJooqRepository repository =
                createRepository(StatementRecordingDataProvider.create(createReadModelResult(false, false, false, false, true)));

        // when
        List<CommentAbuseReportDashboardReadModel> result =
                repository.getReadModelsByPageSizeAndStatusAndCursor(TEST_REPORT_SIZE, null, null, null);

        // then
        assertThat(result).singleElement().satisfies(readModel -> {
            assertThat(readModel.nickname()).isEqualTo(WITHDRAWN_MEMBER_DISPLAY_NICKNAME);
            assertThat(readModel.isWithdrawn()).isEqualTo(BooleanWithUnknown.TRUE.getValue());
        });
    }

    private CommentAbuseReportDashboardJooqRepository createRepository(StatementRecordingDataProvider provider) {
        return new CommentAbuseReportDashboardJooqRepository(provider.createDslContext());
    }

    private Result<?> createReadModelResult() {
        return createReadModelResult(false, false, false, false, false);
    }

    private Result<?> createReadModelResult(
            Boolean isPostDeletedSoftly, Boolean isCommentDeleted, Boolean isCommentDeletedSoftly,
            Boolean isCommentDeletedByAbuseReport, Boolean isWithdrawn) {
        CommentAbuseReportDashboardReadModel readModel = testCommentAbuseReportDashboardReadModel;
        return createResult(new Object[][]{{
                readModel.postUlid(), readModel.path(), readModel.content(), isPostDeletedSoftly, isCommentDeleted,
                isCommentDeletedSoftly, isCommentDeletedByAbuseReport, readModel.reportCount(),
                readModel.status(), readModel.statusValue(), readModel.firstReportedAt(), readModel.lastReportedAt(),
                readModel.isAutoDetected(), readModel.autoDetectedAt(), readModel.displayTimestamp(), readModel.nickname(),
                isWithdrawn}});
    }
}
