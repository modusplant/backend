package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import kr.modusplant.domains.member.common.util.usecase.model.read.ProposalOrBugReportDashboardReadModelTestUtils;
import kr.modusplant.domains.member.domain.enums.ProposalOrBugReportStatus;
import kr.modusplant.domains.member.usecase.model.read.ProposalOrBugReportDashboardReadModel;
import kr.modusplant.shared.library.jackson.JacksonConfig;
import kr.modusplant.shared.library.jackson.ObjectMapperHolder;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import kr.modusplant.shared.library.jpa.exception.NotFoundEntityException;
import org.jooq.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static kr.modusplant.domains.member.common.constant.ReportConstant.*;
import static kr.modusplant.domains.member.domain.exception.enums.MemberErrorCode.NOT_FOUND_PROPOSAL_OR_BUG_REPORT;
import static kr.modusplant.shared.constant.DisplayNickname.WITHDRAWN_MEMBER_DISPLAY_NICKNAME;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ProposalOrBugReportDashboardJooqRepositoryTest implements ProposalOrBugReportDashboardReadModelTestUtils {
    private static final String ORDER_AND_LIMIT = " order by prop_bug_rep.ulid desc fetch next ? rows only";
    private static final Object[] STATUS_BINDINGS = {
            ProposalOrBugReportStatus.UNCHECKED.name(), ProposalOrBugReportStatus.CHECKED.name(),
            ProposalOrBugReportStatus.UNCHECKED.getValue(), ProposalOrBugReportStatus.CHECKED.getValue()};

    @SuppressWarnings("unused")
    private final ObjectMapperHolder objectMapperHolder = new ObjectMapperHolder(JacksonConfig.objectMapper());

    @Test
    @DisplayName("보고서의 식별자로 ProposalOrBugReportDashboardReadModel 반환")
    void testGetReadModelByReportId_givenExistingReport_willReturnProposalOrBugReportDashboardReadModel() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createReadModelResult());
        ProposalOrBugReportDashboardJooqRepository repository = createRepository(provider);

        // when
        ProposalOrBugReportDashboardReadModel result = repository.getReadModelByReportId(TEST_REPORT_ULID);

        // then
        assertThat(result).isEqualTo(testProposalOrBugReportDashboardCheckedReadModel);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql())
                .contains("coalesce(prop_bug_rep.checked_at, prop_bug_rep.created_at) as displayTimestamp")
                .endsWith("from prop_bug_rep join site_member on prop_bug_rep.memb_uuid = site_member.uuid "
                        + "where prop_bug_rep.ulid = ?");
        assertThat(statement.bindings()).startsWith(STATUS_BINDINGS).endsWith(TEST_REPORT_ULID);
    }

    @Test
    @DisplayName("존재하지 않는 보고서 조회 시 예외 반환")
    void testGetReadModelByReportId_givenNotFoundReport_willThrowException() {
        // given
        ProposalOrBugReportDashboardJooqRepository repository =
                createRepository(StatementRecordingDataProvider.create(createResult()));

        // when
        NotFoundEntityException exception = assertThrows(NotFoundEntityException.class,
                () -> repository.getReadModelByReportId(TEST_REPORT_ULID));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(NOT_FOUND_PROPOSAL_OR_BUG_REPORT);
    }

    @Test
    @DisplayName("상태와 마지막 보고서의 식별자로 List 반환")
    void testGetReadModelsByPageSizeAndStatusAndReportId_givenStatusAndLastReportId_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createReadModelResult());
        ProposalOrBugReportDashboardJooqRepository repository = createRepository(provider);

        // when
        List<ProposalOrBugReportDashboardReadModel> result = repository.getReadModelsByPageSizeAndStatusAndReportId(
                TEST_REPORT_SIZE, ProposalOrBugReportStatus.CHECKED.name(), TEST_REPORT_ULID);

        // then
        assertThat(result).isEqualTo(testProposalOrBugReportDashboardCheckedReadModelList);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).endsWith("where (prop_bug_rep.ulid < ? "
                + "and case when prop_bug_rep.checked_at is null then ? else ? end = ?)" + ORDER_AND_LIMIT);
        assertThat(statement.bindings()).startsWith(STATUS_BINDINGS).endsWith(
                TEST_REPORT_ULID, ProposalOrBugReportStatus.UNCHECKED.name(), ProposalOrBugReportStatus.CHECKED.name(),
                ProposalOrBugReportStatus.CHECKED.name(), TEST_REPORT_SIZE + 1L);
    }

    @Test
    @DisplayName("상태와 마지막 보고서의 식별자 없이 조건 없는 List 반환")
    void testGetReadModelsByPageSizeAndStatusAndReportId_givenNullStatusAndNullLastReportId_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createReadModelResult());
        ProposalOrBugReportDashboardJooqRepository repository = createRepository(provider);

        // when
        List<ProposalOrBugReportDashboardReadModel> result =
                repository.getReadModelsByPageSizeAndStatusAndReportId(TEST_REPORT_SIZE, null, null);

        // then
        assertThat(result).isEqualTo(testProposalOrBugReportDashboardCheckedReadModelList);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).doesNotContain(" where ").endsWith(ORDER_AND_LIMIT);
        assertThat(statement.bindings()).hasSize(STATUS_BINDINGS.length + 1).endsWith(TEST_REPORT_SIZE + 1L);
    }

    @Test
    @DisplayName("탈퇴한 회원의 보고서 조회 시 닉네임이 대체된 List 반환")
    void testGetReadModelsByPageSizeAndStatusAndReportId_givenWithdrawnMember_willReturnList() {
        // given
        ProposalOrBugReportDashboardJooqRepository repository =
                createRepository(StatementRecordingDataProvider.create(createReadModelResult(null, true)));

        // when
        List<ProposalOrBugReportDashboardReadModel> result =
                repository.getReadModelsByPageSizeAndStatusAndReportId(TEST_REPORT_SIZE, null, null);

        // then
        assertThat(result).singleElement().satisfies(readModel -> {
            assertThat(readModel.nickname()).isEqualTo(WITHDRAWN_MEMBER_DISPLAY_NICKNAME);
            assertThat(readModel.isWithdrawn()).isTrue();
        });
    }

    private ProposalOrBugReportDashboardJooqRepository createRepository(StatementRecordingDataProvider provider) {
        return new ProposalOrBugReportDashboardJooqRepository(provider.createDslContext());
    }

    private Result<?> createReadModelResult() {
        return createReadModelResult(testProposalOrBugReportDashboardCheckedReadModel.nickname(), false);
    }

    private Result<?> createReadModelResult(String nickname, boolean isWithdrawn) {
        ProposalOrBugReportDashboardReadModel readModel = testProposalOrBugReportDashboardCheckedReadModel;
        return createResult(new Object[][]{{
                readModel.ulid(), readModel.title(), readModel.content(), TEST_REPORT_IMAGE_JSONB, readModel.checkedAt(),
                readModel.createdAt(), readModel.displayTimestamp(), nickname, isWithdrawn,
                readModel.status(), readModel.statusValue()}});
    }
}
