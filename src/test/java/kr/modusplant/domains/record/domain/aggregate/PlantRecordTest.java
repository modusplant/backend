package kr.modusplant.domains.record.domain.aggregate;

import kr.modusplant.domains.record.domain.enums.RecordStatus;
import kr.modusplant.domains.record.domain.vo.RecordAuthorId;
import kr.modusplant.domains.record.domain.vo.RecordDescription;
import kr.modusplant.domains.record.domain.vo.RecordId;
import kr.modusplant.domains.record.domain.vo.RecordVideo;
import kr.modusplant.shared.exception.EmptyValueException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static kr.modusplant.domains.record.domain.exception.enums.RecordErrorCode.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PlantRecordTest {
    private final RecordId recordId = Mockito.mock(RecordId.class);
    private final RecordAuthorId authorId = Mockito.mock(RecordAuthorId.class);
    private final RecordDescription description = Mockito.mock(RecordDescription.class);
    private final RecordVideo video = Mockito.mock(RecordVideo.class);

    @Test
    @DisplayName("모든 값이 주어지면 create로 PlantRecord 반환")
    void testCreate_givenAllValues_willReturnPlantRecord() {
        // when
        PlantRecord result = PlantRecord.create(recordId, authorId, description, video, RecordStatus.PUBLISHED);

        // then
        assertThat(result.getRecordId()).isSameAs(recordId);
        assertThat(result.getAuthorId()).isSameAs(authorId);
        assertThat(result.getDescription()).isSameAs(description);
        assertThat(result.getVideo()).isSameAs(video);
        assertThat(result.getStatus()).isEqualTo(RecordStatus.PUBLISHED);
    }

    @Test
    @DisplayName("설명이 없을 때 create로 PlantRecord 반환")
    void testCreate_givenNullDescription_willReturnPlantRecord() {
        // when
        PlantRecord result = PlantRecord.create(recordId, authorId, null, video, RecordStatus.PUBLISHED);

        // then
        assertThat(result.getDescription()).isEqualTo(RecordDescription.create(null));
    }

    @Test
    @DisplayName("식별자가 없을 때 create 호출 시 예외 반환")
    void testCreate_givenNullRecordId_willThrowException() {
        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                PlantRecord.create(null, authorId, description, video, RecordStatus.PUBLISHED));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(EMPTY_RECORD_ID);
    }

    @Test
    @DisplayName("작성자가 없을 때 create 호출 시 예외 반환")
    void testCreate_givenNullAuthorId_willThrowException() {
        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                PlantRecord.create(recordId, null, description, video, RecordStatus.PUBLISHED));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(EMPTY_RECORD_AUTHOR_ID);
    }

    @Test
    @DisplayName("영상이 없을 때 create 호출 시 예외 반환")
    void testCreate_givenNullVideo_willThrowException() {
        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                PlantRecord.create(recordId, authorId, description, null, RecordStatus.PUBLISHED));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(EMPTY_RECORD_VIDEO);
    }

    @Test
    @DisplayName("상태가 없을 때 create 호출 시 예외 반환")
    void testCreate_givenNullStatus_willThrowException() {
        // when
        EmptyValueException exception = assertThrows(EmptyValueException.class, () ->
                PlantRecord.create(recordId, authorId, description, video, null));

        // then
        assertThat(exception.getErrorCode()).isEqualTo(EMPTY_RECORD_STATUS);
    }
}
