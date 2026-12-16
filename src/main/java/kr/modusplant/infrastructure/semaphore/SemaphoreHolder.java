package kr.modusplant.infrastructure.semaphore;

import kr.modusplant.shared.exception.NotInitializedException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.concurrent.Semaphore;

import static kr.modusplant.shared.exception.enums.GeneralErrorCode.HOLDER_NOT_INITIALIZED;

@Component
public class SemaphoreHolder {
    private static Semaphore staticNotificationSemaphore;
    private static Semaphore staticAdminSemaphore;

    public SemaphoreHolder(@Qualifier("notificationSemaphore") Semaphore notificationSemaphore,
                           @Qualifier("adminSemaphore") Semaphore adminSemaphore) {
        SemaphoreHolder.staticNotificationSemaphore = notificationSemaphore;
        SemaphoreHolder.staticAdminSemaphore = adminSemaphore;
    }

    public static Semaphore getStaticNotificationSemaphore() {
        if (staticNotificationSemaphore == null) {
            throw new NotInitializedException(HOLDER_NOT_INITIALIZED, "staticNotificationSemaphore");
        }
        return staticNotificationSemaphore;
    }

    public static Semaphore getStaticAdminSemaphore() {
        if (staticAdminSemaphore == null) {
            throw new NotInitializedException(HOLDER_NOT_INITIALIZED, "staticAdminSemaphore");
        }
        return staticAdminSemaphore;
    }
}
