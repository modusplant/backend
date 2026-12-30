package kr.modusplant.domains.member.framework.outbound.jpa.mapper.supers;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.ProposalOrBugReportArchiveEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.ProposalOrBugReportEntity;

public interface ProposalOrBugReportArchiveJpaMapper {
    ProposalOrBugReportArchiveEntity toProposalOrBugReportArchiveEntity(ProposalOrBugReportEntity proposalOrBugReportEntity);
}
