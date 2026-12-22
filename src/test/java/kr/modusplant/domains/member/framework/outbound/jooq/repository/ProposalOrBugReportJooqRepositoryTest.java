package kr.modusplant.domains.member.framework.outbound.jooq.repository;

import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider;
import kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.RecordedStatement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.util.List;

import static kr.modusplant.domains.member.common.constant.ReportConstant.*;
import static kr.modusplant.shared.library.jooq.common.helper.StatementRecordingDataProvider.createResult;
import static org.assertj.core.api.Assertions.assertThat;

class ProposalOrBugReportJooqRepositoryTest {

    @Test
    @DisplayName("보고서의 식별자로 이미지 파일 키의 List 반환")
    void testGetImageFileKeysFromReportId_givenReportId_willReturnList() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create(createResult(new Object[][]{
                {TEST_REPORT_PROPOSAL_OR_BUG_IMAGE_PATH_1}, {TEST_REPORT_PROPOSAL_OR_BUG_IMAGE_PATH_2}}));
        ProposalOrBugReportJooqRepository repository = new ProposalOrBugReportJooqRepository(provider.createDslContext());

        // when
        List<String> result = repository.getImageFileKeysFromReportId(TEST_REPORT_ULID);

        // then
        assertThat(result).containsExactly(
                TEST_REPORT_PROPOSAL_OR_BUG_IMAGE_PATH_1, TEST_REPORT_PROPOSAL_OR_BUG_IMAGE_PATH_2);
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).isEqualTo("select jsonb_array_elements(prop_bug_rep.image) ->> 'src' "
                + "from prop_bug_rep where prop_bug_rep.ulid = ?");
        assertThat(statement.bindings()).containsExactly(TEST_REPORT_ULID);
    }

    @Test
    @DisplayName("보고서의 식별자로 보고서 보관 활동 수행")
    void testArchiveByReportId_givenReportId_willArchiveReport() {
        // given
        StatementRecordingDataProvider provider = StatementRecordingDataProvider.create();
        ProposalOrBugReportJooqRepository repository = new ProposalOrBugReportJooqRepository(provider.createDslContext());

        // when
        repository.archiveByReportId(TEST_REPORT_ULID);

        // then
        RecordedStatement statement = provider.getOnlyRecordedStatement();
        assertThat(statement.sql()).isEqualTo("insert into prop_bug_rep_archive "
                + "(ulid, memb_uuid, title, content, created_at, checked_at, archived_at) "
                + "select prop_bug_rep.ulid, prop_bug_rep.memb_uuid, prop_bug_rep.title, prop_bug_rep.content, "
                + "prop_bug_rep.created_at, prop_bug_rep.checked_at, cast(? as timestamp) from prop_bug_rep "
                + "where prop_bug_rep.ulid = ?");
        assertThat(statement.bindings()).hasSize(2);
        assertThat(statement.bindings().getFirst()).isInstanceOf(Timestamp.class);
        assertThat(statement.bindings().getLast()).isEqualTo(TEST_REPORT_ULID);
    }
}
