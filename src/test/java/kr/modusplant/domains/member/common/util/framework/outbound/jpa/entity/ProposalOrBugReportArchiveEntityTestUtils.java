package kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.ProposalOrBugReportArchiveEntity;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.member.common.constant.ReportConstant.*;

public interface ProposalOrBugReportArchiveEntityTestUtils {
    default ProposalOrBugReportArchiveEntity createProposalOrBugReportArchiveEntity() {
        return ProposalOrBugReportArchiveEntity.builder()
                .ulid(TEST_REPORT_ULID)
                .memberUuid(MEMBER_BASIC_USER_UUID)
                .title(TEST_REPORT_TITLE)
                .content(TEST_REPORT_CONTENT)
                .createdAt(TEST_REPORT_CREATED_AT)
                .checkedAt(TEST_REPORT_CHECKED_AT)
                .archivedAt(TEST_REPORT_ARCHIVED_AT)
                .build();
    }
}
