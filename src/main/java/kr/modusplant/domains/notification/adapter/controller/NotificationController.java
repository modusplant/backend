package kr.modusplant.domains.notification.adapter.controller;

import kr.modusplant.domains.comment.domain.event.CommentRegisterEvent;
import kr.modusplant.domains.member.domain.event.CommentLikeEvent;
import kr.modusplant.domains.member.domain.event.PostLikeEvent;
import kr.modusplant.domains.notification.domain.aggregate.Notification;
import kr.modusplant.domains.notification.domain.entity.Actor;
import kr.modusplant.domains.notification.domain.enums.NotificationActionType;
import kr.modusplant.domains.notification.domain.enums.NotificationStatusType;
import kr.modusplant.domains.notification.domain.vo.*;
import kr.modusplant.domains.notification.usecase.port.mapper.NotificationMapper;
import kr.modusplant.domains.notification.usecase.port.repository.*;
import kr.modusplant.domains.notification.usecase.record.NotificationPreview;
import kr.modusplant.domains.notification.usecase.record.NotificationReadModel;
import kr.modusplant.domains.notification.usecase.response.CursorPageResponse;
import kr.modusplant.domains.notification.usecase.response.NotificationResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationMapper notificationMapper;
    private final NotificationRepository notificationRepository;
    private final NotificationQueryRepository notificationQueryRepository;
    private final PostInfoRepository postInfoRepository;
    private final CommentInfoRepository commentInfoRepository;
    private final MemberInfoRepository memberInfoRepository;

    private static final int MAX_NOTIFICATION_SIZE = 50;

    /* ======= 알림함 로직 ======= */
    public CursorPageResponse<NotificationResponse> getNotifications(NotificationStatusType status, UUID currentMemberUuid, String lastUlid, int size) {
        List<NotificationReadModel> readModels = notificationQueryRepository.findByStatusWithCursor(
                status != null ? NotificationStatus.create(status) : null,
                RecipientId.fromUuid(currentMemberUuid),
                lastUlid != null ? NotificationId.create(lastUlid) : null,
                size);
        boolean hasNext = readModels.size() > size;
        List<NotificationResponse> responses = readModels.stream()
                .limit(size)
                .map(notificationMapper::toNotificationResponse)
                .toList();
        String nextUlid = hasNext && !responses.isEmpty() ? responses.getLast().ulid() : null;
        return CursorPageResponse.of(responses, nextUlid, hasNext);
    }

    @Transactional
    public void readNotification(String notificationId, UUID currentMemberUuid) {
        notificationRepository.markAsRead(NotificationId.create(notificationId), RecipientId.fromUuid(currentMemberUuid));
    }

    @Transactional
    public void readAllNotifications(UUID currentMemberUuid) {
        notificationRepository.markAllAsRead(RecipientId.fromUuid(currentMemberUuid));
    }

    public Long countUnreadNotifications(UUID currentMemberUuid) {
        return notificationRepository.countByRecipientIdAndStatus(RecipientId.fromUuid(currentMemberUuid), NotificationStatus.unread());
    }

    /* ======= 알림 생성 로직 ======= */
    @Transactional
    public List<Notification> createPostLikeNotification(PostLikeEvent event) {
        NotificationPreview notificationPreview = postInfoRepository.getNotificationPreviewByPostId(PostId.create(event.getPostUlid()));
        ActorId actorId = ActorId.fromUuid(event.getMemberId());
        Optional<RecipientId> recipientId = Optional.ofNullable(notificationPreview.authorUuid())
                .map(RecipientId::fromUuid)
                .filter(id -> canRecipientBeNoticed(id, actorId));
        if (recipientId.isEmpty() || memberInfoRepository.isWithdrawn(actorId)) {
            return List.of();
        }
        Notification notification = notificationMapper.toPostNotification(
                recipientId.get(),
                Actor.create(actorId, memberInfoRepository.getNicknameByActorId(actorId)),
                NotificationAction.create(NotificationActionType.POST_LIKED),
                PostId.create(event.getPostUlid()),
                ContentPreview.create(notificationPreview.contentPreview())
        );
        return List.of(notificationRepository.saveWithLimit(notification,MAX_NOTIFICATION_SIZE));
    }

    @Transactional
    public List<Notification> createCommentLikeNotification(CommentLikeEvent event) {
        NotificationPreview notificationPreview = commentInfoRepository.getNotificationPreviewByPostIdAndCommentPath(
                PostId.create(event.getPostUlid()), CommentPath.create(event.getCommentPath())
        );
        ActorId actorId = ActorId.fromUuid(event.getMemberId());
        Optional<RecipientId> recipientId = Optional.ofNullable(notificationPreview.authorUuid())
                .map(RecipientId::fromUuid)
                .filter(id -> canRecipientBeNoticed(id, actorId));
        if (recipientId.isEmpty() || memberInfoRepository.isWithdrawn(actorId)) {
            return List.of();
        }
        Notification notification = notificationMapper.toCommentNotification(
                recipientId.get(),
                Actor.create(actorId, memberInfoRepository.getNicknameByActorId(actorId)),
                NotificationAction.create(NotificationActionType.COMMENT_LIKED),
                PostId.create(event.getPostUlid()),
                CommentPath.create(event.getCommentPath()),
                ContentPreview.create(notificationPreview.contentPreview())
        );
        return List.of(notificationRepository.saveWithLimit(notification,MAX_NOTIFICATION_SIZE));
    }

    @Transactional
    public List<Notification> createCommentNotification(CommentRegisterEvent event) {
        ActorId actorId = ActorId.fromUuid(event.getAuthorId());
        if (memberInfoRepository.isWithdrawn(actorId)) {
            return List.of();
        }
        Actor actor = Actor.create(actorId, memberInfoRepository.getNicknameByActorId(actorId));
        PostId postId = PostId.create(event.getPostUlid());
        CommentPath commentPath = CommentPath.create(event.getCommentPath());
        ContentPreview contentPreview = ContentPreview.create(event.getContentPreview());
        Optional<RecipientId> postAuthorId = postInfoRepository.getAuthorIdByPostId(postId);
        List<Notification> savedNotifications = new ArrayList<>();

        // 대댓글인 경우 상위 댓글 작성자 알림
        if (NotificationActionType.valueOf(event.getAction()) == NotificationActionType.COMMENT_REPLY_ADDED) {
            CommentPath parentPath = commentPath.extractParentPath();
            Optional<RecipientId> parentCommentAuthorId = commentInfoRepository.getAuthorIdByPostIdAndCommentPath(postId, parentPath);
            if (parentCommentAuthorId.isPresent() && canRecipientBeNoticed(parentCommentAuthorId.get(), actorId)) {
                savedNotifications.add(notificationRepository.saveWithLimit(
                        notificationMapper.toCommentNotification(
                                parentCommentAuthorId.get(), actor,
                                NotificationAction.create(NotificationActionType.COMMENT_REPLY_ADDED),
                                postId, commentPath, contentPreview
                        ),
                        MAX_NOTIFICATION_SIZE
                ));

                // 게시글 작성자 == 상위 댓글 작성자 인 경우 대댓글 알림 1개만 제공
                if (parentCommentAuthorId.equals(postAuthorId))
                    return savedNotifications;
            }
        }

        // 게시글 작성자 알림 생성
        if (postAuthorId.isPresent() && canRecipientBeNoticed(postAuthorId.get(), actorId)) {
            savedNotifications.add(notificationRepository.saveWithLimit(
                    notificationMapper.toCommentNotification(
                            postAuthorId.get(), actor,
                            NotificationAction.create(NotificationActionType.COMMENT_ADDED),
                            postId, commentPath, contentPreview
                    ),
                    MAX_NOTIFICATION_SIZE
            ));
        }
        return savedNotifications;
    }

    private boolean canRecipientBeNoticed(RecipientId recipientId, ActorId actorId) {
        return !recipientId.getValue().equals(actorId.getValue()) && !memberInfoRepository.isWithdrawn(recipientId);
    }
}
