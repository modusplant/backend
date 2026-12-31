package kr.modusplant.domains.record.framework.outbound.jpa.entity;

import kr.modusplant.domains.record.common.util.framework.outbound.jpa.entity.PlantRecordEntityTestUtils;
import kr.modusplant.domains.record.domain.enums.RecordStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PlantRecordEntityTest implements PlantRecordEntityTestUtils {

    @Test
    @DisplayName("게시된 기록일 때 markAsHidden으로 활동 수행")
    void testMarkAsHidden_givenPublishedRecord_willProcessAction() {
        // given
        PlantRecordEntity plantRecordEntity = createPlantRecordEntityWithStatus(RecordStatus.PUBLISHED);

        // when
        plantRecordEntity.markAsHidden();

        // then
        assertThat(plantRecordEntity.getStatus()).isEqualTo(RecordStatus.HIDDEN);
    }

    @Test
    @DisplayName("숨겨진 기록일 때 markAsPublished로 활동 수행")
    void testMarkAsPublished_givenHiddenRecord_willProcessAction() {
        // given
        PlantRecordEntity plantRecordEntity = createPlantRecordEntityWithStatus(RecordStatus.HIDDEN);

        // when
        plantRecordEntity.markAsPublished();

        // then
        assertThat(plantRecordEntity.getStatus()).isEqualTo(RecordStatus.PUBLISHED);
    }

    @Test
    @DisplayName("게시된 기록일 때 markAsBlocked로 활동 수행")
    void testMarkAsBlocked_givenPublishedRecord_willProcessAction() {
        // given
        PlantRecordEntity plantRecordEntity = createPlantRecordEntityWithStatus(RecordStatus.PUBLISHED);

        // when
        plantRecordEntity.markAsBlocked();

        // then
        assertThat(plantRecordEntity.getStatus()).isEqualTo(RecordStatus.BLOCKED);
    }

    @Test
    @DisplayName("게시된 기록일 때 markAsDeleted로 활동 수행")
    void testMarkAsDeleted_givenPublishedRecord_willProcessAction() {
        // given
        PlantRecordEntity plantRecordEntity = createPlantRecordEntityWithStatus(RecordStatus.PUBLISHED);

        // when
        plantRecordEntity.markAsDeleted();

        // then
        assertThat(plantRecordEntity.getStatus()).isEqualTo(RecordStatus.DELETED);
    }
}
