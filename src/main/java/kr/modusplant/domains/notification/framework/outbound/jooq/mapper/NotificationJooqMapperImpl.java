package kr.modusplant.domains.notification.framework.outbound.jooq.mapper;

import kr.modusplant.domains.notification.domain.enums.NotificationActionType;
import kr.modusplant.domains.notification.domain.enums.NotificationStatusType;
import kr.modusplant.domains.notification.framework.outbound.jooq.mapper.supers.NotificationJooqMapper;
import kr.modusplant.domains.notification.usecase.record.NotificationReadModel;
import org.jooq.Record;
import org.springframework.stereotype.Component;

import static kr.modusplant.jooq.Tables.COMM_NOTIFICATION;
import static kr.modusplant.jooq.Tables.SITE_MEMBER;

@Component
public class NotificationJooqMapperImpl implements NotificationJooqMapper {

    @Override
    public NotificationReadModel toNotificationReadModel(Record record) {
        return new NotificationReadModel(
                record.get(COMM_NOTIFICATION.ULID),
                record.get(COMM_NOTIFICATION.RECIPIENT_ID),
                record.get(COMM_NOTIFICATION.ACTOR_ID),
                record.get(COMM_NOTIFICATION.ACTOR_NICKNAME),
                Boolean.TRUE.equals(record.get(SITE_MEMBER.IS_WITHDRAWN)),
                NotificationActionType.valueOf(record.get(COMM_NOTIFICATION.ACTION)),
                NotificationStatusType.valueOf(record.get(COMM_NOTIFICATION.STATUS)),
                record.get(COMM_NOTIFICATION.POST_ULID),
                record.get(COMM_NOTIFICATION.COMMENT_PATH),
                record.get(COMM_NOTIFICATION.CONTENT_PREVIEW),
                record.get(COMM_NOTIFICATION.CREATED_AT)
        );
    }
}
