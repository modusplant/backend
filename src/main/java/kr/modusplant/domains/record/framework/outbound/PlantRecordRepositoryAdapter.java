package kr.modusplant.domains.record.framework.outbound;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.record.domain.aggregate.PlantRecord;
import kr.modusplant.domains.record.domain.vo.RecordId;
import kr.modusplant.domains.record.framework.outbound.jpa.mapper.supers.PlantRecordJpaMapper;
import kr.modusplant.domains.record.framework.outbound.jpa.repository.PlantRecordJpaRepository;
import kr.modusplant.domains.record.usecase.port.repository.PlantRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class PlantRecordRepositoryAdapter implements PlantRecordRepository {
    private final PlantRecordJpaRepository plantRecordJpaRepository;
    private final MemberJpaRepository memberJpaRepository;
    private final PlantRecordJpaMapper plantRecordJpaMapper;

    @Override
    public boolean existsById(RecordId recordId) {
        return plantRecordJpaRepository.existsByUlid(recordId.getValue());
    }

    @Override
    public void save(PlantRecord plantRecord) {
        MemberEntity authMember = memberJpaRepository.getReferenceById(plantRecord.getAuthorId().getValue());
        plantRecordJpaRepository.save(plantRecordJpaMapper.toPlantRecordEntity(plantRecord, authMember));
    }
}
