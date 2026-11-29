package kr.modusplant.domains.record.usecase.port.repository;

import kr.modusplant.domains.record.domain.aggregate.PlantRecord;
import kr.modusplant.domains.record.domain.vo.RecordId;

public interface PlantRecordRepository {
    boolean existsById(RecordId recordId);

    void save(PlantRecord plantRecord);
}
