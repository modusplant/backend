package kr.modusplant.domains.notification.usecase.port.repository;

import jakarta.annotation.Nullable;
import kr.modusplant.domains.notification.domain.vo.NotificationId;
import kr.modusplant.domains.notification.domain.vo.NotificationStatus;
import kr.modusplant.domains.notification.domain.vo.RecipientId;
import kr.modusplant.domains.notification.usecase.record.NotificationReadModel;

import java.util.List;

public interface NotificationQueryRepository {
    List<NotificationReadModel> findByStatusWithCursor(
            @Nullable NotificationStatus status, RecipientId recipientId, @Nullable NotificationId cursorNotificationId, int size);
}
