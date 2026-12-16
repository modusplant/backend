package kr.modusplant.infrastructure.semaphore;

import kr.modusplant.shared.exception.NotInitializedException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.Semaphore;

import static kr.modusplant.shared.exception.enums.GeneralErrorCode.HOLDER_NOT_INITIALIZED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SemaphoreHolderTest {
    private static final String STATIC_NOTIFICATION_SEMAPHORE = "staticNotificationSemaphore";
    private static final String STATIC_ADMIN_SEMAPHORE = "staticAdminSemaphore";

    private final Semaphore notificationSemaphore = Mockito.mock(Semaphore.class);
    private final Semaphore adminSemaphore = Mockito.mock(Semaphore.class);

    private Object originalStaticNotificationSemaphore;
    private Object originalStaticAdminSemaphore;

    @BeforeEach
    void saveStaticSemaphores() {
        originalStaticNotificationSemaphore = ReflectionTestUtils.getField(SemaphoreHolder.class, STATIC_NOTIFICATION_SEMAPHORE);
        originalStaticAdminSemaphore = ReflectionTestUtils.getField(SemaphoreHolder.class, STATIC_ADMIN_SEMAPHORE);
    }

    @AfterEach
    void restoreStaticSemaphores() {
        ReflectionTestUtils.setField(SemaphoreHolder.class, STATIC_NOTIFICATION_SEMAPHORE, originalStaticNotificationSemaphore);
        ReflectionTestUtils.setField(SemaphoreHolder.class, STATIC_ADMIN_SEMAPHORE, originalStaticAdminSemaphore);
    }

    @Test
    @DisplayName("초기화된 홀더로 알림 Semaphore 반환")
    void testGetStaticNotificationSemaphore_givenInitializedHolder_willReturnSemaphore() {
        // given
        new SemaphoreHolder(notificationSemaphore, adminSemaphore);

        // when
        Semaphore result = SemaphoreHolder.getStaticNotificationSemaphore();

        // then
        assertThat(result).isSameAs(notificationSemaphore);
    }

    @Test
    @DisplayName("초기화되지 않은 홀더로 알림 세마포어 조회 시 예외 반환")
    void testGetStaticNotificationSemaphore_givenUninitializedHolder_willThrowException() {
        // given
        ReflectionTestUtils.setField(SemaphoreHolder.class, STATIC_NOTIFICATION_SEMAPHORE, null);

        // when
        NotInitializedException exception =
                assertThrows(NotInitializedException.class, SemaphoreHolder::getStaticNotificationSemaphore);

        // then
        assertThat(exception.getErrorCode()).isEqualTo(HOLDER_NOT_INITIALIZED);
    }

    @Test
    @DisplayName("초기화된 홀더로 관리자 Semaphore 반환")
    void testGetStaticAdminSemaphore_givenInitializedHolder_willReturnSemaphore() {
        // given
        new SemaphoreHolder(notificationSemaphore, adminSemaphore);

        // when
        Semaphore result = SemaphoreHolder.getStaticAdminSemaphore();

        // then
        assertThat(result).isSameAs(adminSemaphore);
    }

    @Test
    @DisplayName("초기화되지 않은 홀더로 관리자 세마포어 조회 시 예외 반환")
    void testGetStaticAdminSemaphore_givenUninitializedHolder_willThrowException() {
        // given
        ReflectionTestUtils.setField(SemaphoreHolder.class, STATIC_ADMIN_SEMAPHORE, null);

        // when
        NotInitializedException exception =
                assertThrows(NotInitializedException.class, SemaphoreHolder::getStaticAdminSemaphore);

        // then
        assertThat(exception.getErrorCode()).isEqualTo(HOLDER_NOT_INITIALIZED);
    }
}
