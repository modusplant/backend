package kr.modusplant.domains.notification.framework.outbound;

import jakarta.annotation.Nullable;
import kr.modusplant.domains.notification.domain.vo.NotificationId;
import kr.modusplant.domains.notification.domain.vo.NotificationStatus;
import kr.modusplant.domains.notification.domain.vo.RecipientId;
import kr.modusplant.domains.notification.framework.outbound.jooq.repository.NotificationQueryJooqRepository;
import kr.modusplant.domains.notification.usecase.port.repository.NotificationQueryRepository;
import kr.modusplant.domains.notification.usecase.record.NotificationReadModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class NotificationQueryRepositoryAdapter implements NotificationQueryRepository {
    private final NotificationQueryJooqRepository notificationQueryJooqRepository;

    @Override
    public List<NotificationReadModel> findByStatusWithCursor(
            @Nullable NotificationStatus status, RecipientId recipientId, @Nullable NotificationId cursorNotificationId, int size) {
        return notificationQueryJooqRepository.findByStatusWithCursor(
                status != null ? status.getStatus() : null,
                recipientId.getValue(),
                cursorNotificationId != null ? cursorNotificationId.getValue() : null,
                size);
    }
}
