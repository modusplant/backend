package kr.modusplant.domains.notification.usecase.port.repository;

import kr.modusplant.domains.notification.domain.vo.PostId;
import kr.modusplant.domains.notification.domain.vo.RecipientId;
import kr.modusplant.domains.notification.usecase.record.NotificationPreview;

import java.util.Optional;

public interface PostInfoRepository {

    NotificationPreview getNotificationPreviewByPostId(PostId postId);

    Optional<RecipientId> getAuthorIdByPostId(PostId postId);
}
