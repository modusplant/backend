package kr.modusplant.domains.record.framework.outbound.jpa.mapper.supers;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.record.domain.aggregate.PlantRecord;
import kr.modusplant.domains.record.framework.outbound.jpa.entity.PlantRecordEntity;

public interface PlantRecordJpaMapper {
    PlantRecordEntity toPlantRecordEntity(PlantRecord plantRecord, MemberEntity authMember);
}
