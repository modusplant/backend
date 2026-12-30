package kr.modusplant.domains.member.framework.outbound.jpa.mapper;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.ProposalOrBugReportArchiveEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.ProposalOrBugReportEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.mapper.supers.ProposalOrBugReportArchiveJpaMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class ProposalOrBugReportArchiveJpaMapperImpl implements ProposalOrBugReportArchiveJpaMapper {
    @Override
    public ProposalOrBugReportArchiveEntity toProposalOrBugReportArchiveEntity(ProposalOrBugReportEntity proposalOrBugReportEntity) {
        return ProposalOrBugReportArchiveEntity.builder()
                .ulid(proposalOrBugReportEntity.getUlid())
                .memberUuid(proposalOrBugReportEntity.getMember().getUuid())
                .title(proposalOrBugReportEntity.getTitle())
                .content(proposalOrBugReportEntity.getContent())
                .createdAt(proposalOrBugReportEntity.getCreatedAt())
                .checkedAt(proposalOrBugReportEntity.getCheckedAt())
                .archivedAt(LocalDateTime.now())
                .build();
    }
}
