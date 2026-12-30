package kr.modusplant.domains.member.framework.outbound.jpa.repository;

import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.ProposalOrBugReportArchiveEntityTestUtils;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.ProposalOrBugReportArchiveEntity;
import kr.modusplant.infrastructure.context.RepositoryOnlyContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import static org.assertj.core.api.Assertions.assertThat;

@RepositoryOnlyContext
class ProposalOrBugReportArchiveJpaRepositoryTest implements ProposalOrBugReportArchiveEntityTestUtils {
    private final ProposalOrBugReportArchiveJpaRepository proposalOrBugReportArchiveJpaRepository;
    private final TestEntityManager entityManager;

    @Autowired
    ProposalOrBugReportArchiveJpaRepositoryTest(
            ProposalOrBugReportArchiveJpaRepository proposalOrBugReportArchiveJpaRepository, TestEntityManager entityManager) {
        this.proposalOrBugReportArchiveJpaRepository = proposalOrBugReportArchiveJpaRepository;
        this.entityManager = entityManager;
    }

    @Test
    @DisplayName("저장한 보관 보고서의 식별자로 Optional 반환")
    void testFindById_givenSavedArchive_willReturnOptional() {
        // given
        ProposalOrBugReportArchiveEntity archiveEntity = createProposalOrBugReportArchiveEntity();
        proposalOrBugReportArchiveJpaRepository.save(archiveEntity);
        entityManager.flush();
        entityManager.clear();

        // when & then
        assertThat(proposalOrBugReportArchiveJpaRepository.findById(archiveEntity.getUlid()))
                .get().usingRecursiveComparison().isEqualTo(archiveEntity);
    }
}
