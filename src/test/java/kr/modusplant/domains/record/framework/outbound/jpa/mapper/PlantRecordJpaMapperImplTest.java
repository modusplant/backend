package kr.modusplant.domains.record.framework.outbound.jpa.mapper;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.record.domain.aggregate.PlantRecord;
import kr.modusplant.domains.record.domain.enums.RecordStatus;
import kr.modusplant.domains.record.domain.vo.RecordDescription;
import kr.modusplant.domains.record.domain.vo.RecordId;
import kr.modusplant.domains.record.domain.vo.RecordVideo;
import kr.modusplant.domains.record.framework.outbound.jpa.entity.PlantRecordEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static kr.modusplant.domains.record.common.constant.RecordConstant.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

class PlantRecordJpaMapperImplTest {
    private final PlantRecordJpaMapperImpl plantRecordJpaMapper = new PlantRecordJpaMapperImpl();

    @Test
    @DisplayName("식물 기록이 주어지면 toPlantRecordEntity로 PlantRecordEntity 반환")
    void testToPlantRecordEntity_givenPlantRecord_willReturnPlantRecordEntity() {
        // given
        PlantRecord plantRecord = Mockito.mock(PlantRecord.class);
        RecordId recordId = Mockito.mock(RecordId.class);
        RecordDescription description = Mockito.mock(RecordDescription.class);
        RecordVideo video = Mockito.mock(RecordVideo.class);
        MemberEntity member = Mockito.mock(MemberEntity.class);
        given(plantRecord.getRecordId()).willReturn(recordId);
        given(plantRecord.getDescription()).willReturn(description);
        given(plantRecord.getVideo()).willReturn(video);
        given(plantRecord.getStatus()).willReturn(RecordStatus.HIDDEN);
        given(recordId.getValue()).willReturn(TEST_RECORD_ULID);
        given(description.getValue()).willReturn(TEST_RECORD_DESCRIPTION);
        given(video.getOriginalFilename()).willReturn(TEST_RECORD_ORIGINAL_FILENAME);
        given(video.getVideoKey()).willReturn(TEST_RECORD_VIDEO_KEY);
        given(video.getThumbnailKey()).willReturn(TEST_RECORD_THUMBNAIL_KEY);
        given(video.getContentType()).willReturn(TEST_RECORD_MP4_CONTENT_TYPE);
        given(video.getSizeBytes()).willReturn(TEST_RECORD_SIZE_BYTES);

        // when
        PlantRecordEntity result = plantRecordJpaMapper.toPlantRecordEntity(plantRecord, member);

        // then
        assertThat(result.getUlid()).isEqualTo(TEST_RECORD_ULID);
        assertThat(result.getAuthMember()).isSameAs(member);
        assertThat(result.getDescription()).isEqualTo(TEST_RECORD_DESCRIPTION);
        assertThat(result.getOriginalFilename()).isEqualTo(TEST_RECORD_ORIGINAL_FILENAME);
        assertThat(result.getVideoKey()).isEqualTo(TEST_RECORD_VIDEO_KEY);
        assertThat(result.getThumbnailKey()).isEqualTo(TEST_RECORD_THUMBNAIL_KEY);
        assertThat(result.getContentType()).isEqualTo(TEST_RECORD_MP4_CONTENT_TYPE);
        assertThat(result.getSizeBytes()).isEqualTo(TEST_RECORD_SIZE_BYTES);
        assertThat(result.getStatus()).isEqualTo(RecordStatus.HIDDEN);
    }
}
