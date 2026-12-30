package kr.modusplant.domains.notification.framework.outbound.scheduler;

import kr.modusplant.domains.notification.framework.outbound.jpa.repository.NotificationJpaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

class NotificationCleanUpSchedulerTest {
    private final NotificationJpaRepository notificationJpaRepository = Mockito.mock(NotificationJpaRepository.class);
    private final NotificationCleanUpScheduler notificationCleanUpScheduler =
            new NotificationCleanUpScheduler(notificationJpaRepository);

    @Test
    @DisplayName("30일이 지난 알림 삭제 수행")
    void testCleanup_givenSchedule_willProcessDelete() {
        // given
        LocalDateTime before = LocalDateTime.now().minusDays(30);

        // when
        notificationCleanUpScheduler.cleanup();

        // then
        ArgumentCaptor<LocalDateTime> captor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(notificationJpaRepository).deleteByCreatedAtBefore(captor.capture());
        assertThat(captor.getValue()).isBetween(before, LocalDateTime.now().minusDays(30));
    }
}
