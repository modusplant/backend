package kr.modusplant.domains.record.framework.outbound;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.record.domain.aggregate.PlantRecord;
import kr.modusplant.domains.record.domain.vo.RecordAuthorId;
import kr.modusplant.domains.record.domain.vo.RecordId;
import kr.modusplant.domains.record.framework.outbound.jpa.entity.PlantRecordEntity;
import kr.modusplant.domains.record.framework.outbound.jpa.mapper.supers.PlantRecordJpaMapper;
import kr.modusplant.domains.record.framework.outbound.jpa.repository.PlantRecordJpaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

class PlantRecordRepositoryAdapterTest {
    private final PlantRecordJpaRepository plantRecordJpaRepository = Mockito.mock(PlantRecordJpaRepository.class);
    private final MemberJpaRepository memberJpaRepository = Mockito.mock(MemberJpaRepository.class);
    private final PlantRecordJpaMapper plantRecordJpaMapper = Mockito.mock(PlantRecordJpaMapper.class);
    private final PlantRecordRepositoryAdapter plantRecordRepositoryAdapter =
            new PlantRecordRepositoryAdapter(plantRecordJpaRepository, memberJpaRepository, plantRecordJpaMapper);

    @Test
    @DisplayName("저장된 식물 기록의 식별자이면 true 반환")
    void testExistsById_givenSavedRecordId_willReturnTrue() {
        // given
        RecordId recordId = Mockito.mock(RecordId.class);
        given(recordId.getValue()).willReturn("record-ulid");
        given(plantRecordJpaRepository.existsByUlid("record-ulid")).willReturn(true);

        // when
        boolean result = plantRecordRepositoryAdapter.existsById(recordId);

        // then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("작성자를 참조하는 식물 기록 저장 수행")
    void testSave_givenPlantRecord_willProcessSave() {
        // given
        UUID authorUuid = UUID.randomUUID();
        PlantRecord plantRecord = Mockito.mock(PlantRecord.class);
        RecordAuthorId authorId = Mockito.mock(RecordAuthorId.class);
        MemberEntity member = Mockito.mock(MemberEntity.class);
        PlantRecordEntity plantRecordEntity = Mockito.mock(PlantRecordEntity.class);
        given(plantRecord.getAuthorId()).willReturn(authorId);
        given(authorId.getValue()).willReturn(authorUuid);
        given(memberJpaRepository.getReferenceById(authorUuid)).willReturn(member);
        given(plantRecordJpaMapper.toPlantRecordEntity(plantRecord, member)).willReturn(plantRecordEntity);

        // when
        plantRecordRepositoryAdapter.save(plantRecord);

        // then
        verify(plantRecordJpaRepository).save(plantRecordEntity);
    }
}
