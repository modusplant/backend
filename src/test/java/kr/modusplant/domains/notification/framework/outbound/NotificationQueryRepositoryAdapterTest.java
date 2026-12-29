package kr.modusplant.domains.notification.framework.outbound;

import kr.modusplant.domains.notification.common.util.domain.aggregate.NotificationTestUtils;
import kr.modusplant.domains.notification.common.util.usecase.record.NotificationReadModelTestUtils;
import kr.modusplant.domains.notification.domain.enums.NotificationStatusType;
import kr.modusplant.domains.notification.framework.outbound.jooq.repository.NotificationQueryJooqRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static kr.modusplant.domains.notification.common.constant.NotificationConstant.TEST_NOTIFICATION_RECIPIENT_ID;
import static kr.modusplant.domains.notification.common.constant.NotificationConstant.TEST_NOTIFICATION_ULID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

class NotificationQueryRepositoryAdapterTest implements NotificationTestUtils, NotificationReadModelTestUtils {
    private final NotificationQueryJooqRepository notificationQueryJooqRepository = Mockito.mock(NotificationQueryJooqRepository.class);
    private final NotificationQueryRepositoryAdapter notificationQueryRepositoryAdapter =
            new NotificationQueryRepositoryAdapter(notificationQueryJooqRepository);

    @Test
    @DisplayName("상태와 커서로 List 반환")
    void testFindByStatusWithCursor_givenStatusAndCursor_willReturnList() {
        // given
        given(notificationQueryJooqRepository.findByStatusWithCursor(
                NotificationStatusType.READ, TEST_NOTIFICATION_RECIPIENT_ID, TEST_NOTIFICATION_ULID, 10))
                .willReturn(List.of(TEST_POST_LIKED_READ_NOTIFICATION_READ_MODEL));

        // when & then
        assertThat(notificationQueryRepositoryAdapter.findByStatusWithCursor(
                testNotificationStatusRead, testRecipientId, testNotificationId, 10))
                .containsExactly(TEST_POST_LIKED_READ_NOTIFICATION_READ_MODEL);
    }

    @Test
    @DisplayName("상태와 커서 없이 List 반환")
    void testFindByStatusWithCursor_givenNullStatusAndNullCursor_willReturnList() {
        // given
        given(notificationQueryJooqRepository.findByStatusWithCursor(null, TEST_NOTIFICATION_RECIPIENT_ID, null, 10))
                .willReturn(List.of(TEST_POST_LIKED_READ_NOTIFICATION_READ_MODEL));

        // when & then
        assertThat(notificationQueryRepositoryAdapter.findByStatusWithCursor(null, testRecipientId, null, 10))
                .containsExactly(TEST_POST_LIKED_READ_NOTIFICATION_READ_MODEL);
    }
}
