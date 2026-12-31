package kr.modusplant.domains.record.common.util.framework.outbound.jpa.entity;

import kr.modusplant.domains.record.domain.enums.RecordStatus;
import kr.modusplant.domains.record.framework.outbound.jpa.entity.PlantRecordEntity;

import static kr.modusplant.domains.record.common.constant.RecordConstant.*;

public interface PlantRecordEntityTestUtils {
    default PlantRecordEntity createPlantRecordEntityWithStatus(RecordStatus status) {
        return PlantRecordEntity.builder()
                .ulid(TEST_RECORD_ULID)
                .originalFilename(TEST_RECORD_ORIGINAL_FILENAME)
                .videoKey(TEST_RECORD_VIDEO_KEY)
                .thumbnailKey(TEST_RECORD_THUMBNAIL_KEY)
                .contentType(TEST_RECORD_MP4_CONTENT_TYPE)
                .sizeBytes(TEST_RECORD_SIZE_BYTES)
                .status(status)
                .build();
    }
}
