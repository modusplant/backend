package kr.modusplant.domains.notification.usecase.port.messaging;

import kr.modusplant.domains.notification.domain.aggregate.Notification;

public interface NotificationSender {
    void send(Notification notification);
}
