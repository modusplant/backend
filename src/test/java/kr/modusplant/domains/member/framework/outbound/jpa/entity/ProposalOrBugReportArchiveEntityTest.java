package kr.modusplant.domains.member.framework.outbound.jpa.entity;

import kr.modusplant.domains.member.common.util.framework.outbound.jpa.entity.ProposalOrBugReportArchiveEntityTestUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static kr.modusplant.domains.member.common.util.domain.vo.MemberIdTestUtils.testMemberId;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ProposalOrBugReportArchiveEntityTest implements ProposalOrBugReportArchiveEntityTestUtils {
    private final ProposalOrBugReportArchiveEntity archiveEntity = createProposalOrBugReportArchiveEntity();

    @Test
    @DisplayName("같은 객체로 true 반환")
    void testEquals_givenSameObject_willReturnTrue() {
        //noinspection EqualsWithItself
        assertEquals(archiveEntity, archiveEntity);
    }

    @Test
    @DisplayName("다른 클래스의 객체로 false 반환")
    void testEquals_givenObjectOfDifferentClass_willReturnFalse() {
        //noinspection AssertBetweenInconvertibleTypes
        assertNotEquals(testMemberId, archiveEntity);
    }

    @Test
    @DisplayName("식별자가 같은 객체로 true 반환")
    void testEquals_givenObjectWithSameUlid_willReturnTrue() {
        assertEquals(archiveEntity,
                ProposalOrBugReportArchiveEntity.builder().proposalOrBugReportArchive(archiveEntity).title(null).build());
    }

    @Test
    @DisplayName("식별자가 다른 객체로 false 반환")
    void testEquals_givenObjectWithDifferentUlid_willReturnFalse() {
        assertNotEquals(archiveEntity,
                ProposalOrBugReportArchiveEntity.builder().proposalOrBugReportArchive(archiveEntity).ulid(null).build());
    }

    @Test
    @DisplayName("식별자가 같은 객체로 같은 해시 코드 반환")
    void testHashCode_givenObjectWithSameUlid_willReturnSameHashCode() {
        assertEquals(archiveEntity.hashCode(),
                ProposalOrBugReportArchiveEntity.builder().proposalOrBugReportArchive(archiveEntity).title(null).build().hashCode());
    }
}
