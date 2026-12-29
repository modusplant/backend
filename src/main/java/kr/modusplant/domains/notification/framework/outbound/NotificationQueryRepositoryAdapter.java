package kr.modusplant.domains.notification.framework.outbound;

import kr.modusplant.domains.notification.domain.enums.NotificationStatusType;
import kr.modusplant.domains.notification.framework.outbound.jooq.repository.NotificationQueryJooqRepository;
import kr.modusplant.domains.notification.usecase.port.repository.NotificationQueryRepository;
import kr.modusplant.domains.notification.usecase.record.NotificationReadModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class NotificationQueryRepositoryAdapter implements NotificationQueryRepository {
    private final NotificationQueryJooqRepository notificationQueryJooqRepository;

    @Override
    public List<NotificationReadModel> findByStatusWithCursor(NotificationStatusType status, UUID currentMemberUuid, String cursorUlid, int size) {
        return notificationQueryJooqRepository.findByStatusWithCursor(status, currentMemberUuid, cursorUlid, size);
    }
}
