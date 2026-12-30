package kr.modusplant.domains.member.framework.outbound.jpa.mapper;

import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.ProposalBugReportEntityTestUtils;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.ProposalOrBugReportArchiveEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.ProposalOrBugReportEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.mapper.supers.ProposalOrBugReportArchiveJpaMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.member.common.constant.ReportConstant.*;
import static org.assertj.core.api.Assertions.assertThat;

class ProposalOrBugReportArchiveJpaMapperImplTest implements ProposalBugReportEntityTestUtils {
    private final ProposalOrBugReportArchiveJpaMapper proposalOrBugReportArchiveJpaMapper =
            new ProposalOrBugReportArchiveJpaMapperImpl();

    @Test
    @DisplayName("보고서 엔티티로 ProposalOrBugReportArchiveEntity 반환")
    void testToProposalOrBugReportArchiveEntity_givenReportEntity_willReturnProposalOrBugReportArchiveEntity() {
        // given
        ProposalOrBugReportEntity reportEntity = createProposalBugReportEntityBuilder()
                .member(createMemberBasicUserEntityWithUuid())
                .checkedAt(TEST_REPORT_CHECKED_AT)
                .build();
        ReflectionTestUtils.setField(reportEntity, "createdAt", TEST_REPORT_CREATED_AT);

        // when
        ProposalOrBugReportArchiveEntity result = proposalOrBugReportArchiveJpaMapper.toProposalOrBugReportArchiveEntity(reportEntity);

        // then
        assertThat(result.getUlid()).isEqualTo(TEST_REPORT_ULID);
        assertThat(result.getMemberUuid()).isEqualTo(MEMBER_BASIC_USER_UUID);
        assertThat(result.getTitle()).isEqualTo(TEST_REPORT_TITLE);
        assertThat(result.getContent()).isEqualTo(TEST_REPORT_CONTENT);
        assertThat(result.getCreatedAt()).isEqualTo(TEST_REPORT_CREATED_AT);
        assertThat(result.getCheckedAt()).isEqualTo(TEST_REPORT_CHECKED_AT);
        assertThat(result.getArchivedAt()).isNotNull();
    }
}
