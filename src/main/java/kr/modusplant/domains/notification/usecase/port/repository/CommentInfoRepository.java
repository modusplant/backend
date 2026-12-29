package kr.modusplant.domains.notification.usecase.port.repository;

import kr.modusplant.domains.notification.domain.vo.CommentPath;
import kr.modusplant.domains.notification.domain.vo.PostId;
import kr.modusplant.domains.notification.domain.vo.RecipientId;
import kr.modusplant.domains.notification.usecase.record.NotificationPreview;

import java.util.Optional;

public interface CommentInfoRepository {
    Optional<RecipientId> getAuthorIdByPostIdAndCommentPath(PostId postId, CommentPath commentPath);

    NotificationPreview getNotificationPreviewByPostIdAndCommentPath(PostId postId, CommentPath commentPath);
}
