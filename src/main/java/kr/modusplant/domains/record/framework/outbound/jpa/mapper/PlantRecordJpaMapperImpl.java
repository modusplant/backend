package kr.modusplant.domains.record.framework.outbound.jpa.mapper;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.record.domain.aggregate.PlantRecord;
import kr.modusplant.domains.record.domain.vo.RecordVideo;
import kr.modusplant.domains.record.framework.outbound.jpa.entity.PlantRecordEntity;
import kr.modusplant.domains.record.framework.outbound.jpa.mapper.supers.PlantRecordJpaMapper;
import org.springframework.stereotype.Component;

@Component
public class PlantRecordJpaMapperImpl implements PlantRecordJpaMapper {

    @Override
    public PlantRecordEntity toPlantRecordEntity(PlantRecord plantRecord, MemberEntity authMember) {
        RecordVideo video = plantRecord.getVideo();
        return PlantRecordEntity.builder()
                .ulid(plantRecord.getRecordId().getValue())
                .authMember(authMember)
                .description(plantRecord.getDescription().getValue())
                .originalFilename(video.getOriginalFilename())
                .videoKey(video.getVideoKey())
                .thumbnailKey(video.getThumbnailKey())
                .contentType(video.getContentType())
                .sizeBytes(video.getSizeBytes())
                .isPublished(plantRecord.getPublishedStatus())
                .build();
    }
}
