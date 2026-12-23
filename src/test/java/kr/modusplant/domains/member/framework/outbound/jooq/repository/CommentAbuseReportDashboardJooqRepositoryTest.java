package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import kr.modusplant.domains.member.common.util.usecase.model.read.CommentAbuseReportDashboardReadModelTestUtils;
import kr.modusplant.domains.member.domain.enums.AbuseReportStatus;
import kr.modusplant.domains.member.usecase.model.read.CommentAbuseReportDashboardReadModel;
import kr.modusplant.shared.enums.BooleanWithUnknown;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import org.jooq.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.member.common.constant.ReportConstant.TEST_REPORT_SIZE;
import static kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode.NOT_FOUND_COMMENT_ABUSE_REPORT;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CommentAbuseReportDashboardJooqRepositoryTest implements CommentAbuseReportDashboardReadModelTestUtils {
    private static final String ORDER_AND_LIMIT = " order by comm_comment_abuse_report_dashboard.post_ulid desc, "
            + "comm_comment_abuse_report_dashboard.path desc fetch next ? rows only";
    private static final Object[] STATUS_VALUE_BINDINGS = {
            AbuseReportStatus.UNCHECKED.name(), AbuseReportStatus.UNCHECKED.getValue(),
            AbuseReportStatus.DISMISSED.name(), AbuseReportStatus.DISMISSED.getValue(),
            AbuseReportStatus.BLINDED.getValue()};

    @Test
    @DisplayName("게시글의 식별자와 댓글 경로로 CommentAbuseReportDashboardReadModel 반환")
    void testGetReadModelByPostUlidAndPath_givenExistingReport_willReturnCommentAbuseReportDashboardReadModel() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createReadModelResult());
        CommentAbuseReportDashboardJooqRepository repository = createRepository(provider);

        // when
        CommentAbuseReportDashboardReadModel result =
                repository.getReadModelByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH);

        // then
        assertThat(result).isEqualTo(testCommentAbuseReportDashboardReadModel);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).endsWith("from comm_comment_abuse_report_dashboard "
                + "left outer join comm_comment on (comm_comment_abuse_report_dashboard.post_ulid = comm_comment.post_ulid "
                + "and comm_comment_abuse_report_dashboard.path = comm_comment.path) "
                + "left outer join site_member on comm_comment.auth_memb_uuid = site_member.uuid "
                + "where (comm_comment_abuse_report_dashboard.post_ulid = ? and comm_comment_abuse_report_dashboard.path = ?)");
        assertThat(statement.bindings()).startsWith(STATUS_VALUE_BINDINGS).endsWith(TEST_POST_ULID, TEST_COMMENT_PATH);
    }

    @Test
    @DisplayName("존재하지 않는 신고 조회 시 예외 반환")
    void testGetReadModelByPostUlidAndPath_givenNotFoundReport_willThrowException() {
        // given
        CommentAbuseReportDashboardJooqRepository repository =
                createRepository(StatementRecordingDataProvider.create(createResult()));

        // when
        NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                () -> repository.getReadModelByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(NOT_FOUND_COMMENT_ABUSE_REPORT);
    }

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
        assertThat(statement.sql()).endsWith("where ((comm_comment_abuse_report_dashboard.post_ulid < ? "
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

    @Test
    @DisplayName("댓글이 없는 신고 조회 시 탈퇴 여부를 알 수 없는 CommentAbuseReportDashboardReadModel 반환")
    void testGetReadModelByPostUlidAndPath_givenReportWithoutComment_willReturnCommentAbuseReportDashboardReadModel() {
        // given
        CommentAbuseReportDashboardJooqRepository repository =
                createRepository(StatementRecordingDataProvider.create(createReadModelResult(null)));

        // when
        CommentAbuseReportDashboardReadModel result =
                repository.getReadModelByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH);

        // then
        assertThat(result.isWithdrawn()).isEqualTo(BooleanWithUnknown.UNKNOWN.getValue());
    }

    private CommentAbuseReportDashboardJooqRepository createRepository(StatementRecordingDataProvider provider) {
        return new CommentAbuseReportDashboardJooqRepository(provider.createDslContext());
    }

    private Result<?> createReadModelResult() {
        return createReadModelResult(false);
    }

    private Result<?> createReadModelResult(Boolean isWithdrawn) {
        CommentAbuseReportDashboardReadModel readModel = testCommentAbuseReportDashboardReadModel;
        return createResult(new Object[][]{{
                readModel.postUlid(), readModel.path(), readModel.content(), readModel.reportCount(),
                readModel.status(), readModel.statusValue(), readModel.firstReportedAt(), readModel.lastReportedAt(),
                readModel.isAutoDetected(), readModel.autoDetectedAt(), readModel.displayTimestamp(), readModel.nickname(),
                isWithdrawn}});
    }
}
