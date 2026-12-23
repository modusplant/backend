package kr.modusplant.domains.member.common.util.usecase.model.read;

import kr.modusplant.domains.member.domain.enums.ProposalOrBugReportStatus;
import kr.modusplant.domains.member.usecase.model.read.ProposalOrBugReportDashboardReadModel;

import java.util.List;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_NICKNAME;
import static kr.modusplant.domains.member.common.constant.ReportConstant.*;

public interface ProposalOrBugReportDashboardReadModelTestUtils {
    ProposalOrBugReportDashboardReadModel testProposalOrBugReportDashboardCheckedReadModel =
            new ProposalOrBugReportDashboardReadModel(
                    TEST_REPORT_ULID,
                    TEST_REPORT_TITLE,
                    TEST_REPORT_CONTENT,
                    TEST_REPORT_IMAGE_JSON_NODE,
                    TEST_REPORT_CHECKED_AT,
                    TEST_REPORT_CREATED_AT,
                    TEST_REPORT_CHECKED_AT,
                    MEMBER_BASIC_USER_NICKNAME,
                    false,
                    ProposalOrBugReportStatus.CHECKED.name(),
                    ProposalOrBugReportStatus.CHECKED.getValue());
    List<ProposalOrBugReportDashboardReadModel> testProposalOrBugReportDashboardCheckedReadModelList =
            List.of(testProposalOrBugReportDashboardCheckedReadModel);
}
