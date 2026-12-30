package kr.modusplant.domains.notification.adapter.mapper;

import kr.modusplant.domains.notification.common.util.domain.aggregate.NotificationTestUtils;
import kr.modusplant.domains.notification.domain.aggregate.Notification;
import kr.modusplant.domains.notification.domain.enums.NotificationActionType;
import kr.modusplant.domains.notification.domain.enums.NotificationStatusType;
import kr.modusplant.domains.notification.domain.vo.NotificationStatus;
import kr.modusplant.domains.notification.usecase.port.mapper.NotificationMapper;
import kr.modusplant.domains.notification.usecase.record.NotificationReadModel;
import kr.modusplant.domains.notification.usecase.response.NotificationResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static kr.modusplant.domains.notification.common.constant.NotificationConstant.*;
import static kr.modusplant.shared.constant.DisplayNickname.WITHDRAWN_MEMBER_DISPLAY_NICKNAME;
import static org.junit.jupiter.api.Assertions.*;

class NotificationMapperImplTest implements NotificationTestUtils {
    private final NotificationMapper notificationMapper = new NotificationMapperImpl();

    @Test
    @DisplayName("toNotificationResponse로 NotificationResponse 반환하기")
    void testToNotificationResponse_givenReadModel_willReturnResponse() {
        // given
        LocalDateTime createdAt = LocalDateTime.now();
        NotificationReadModel readModel = new NotificationReadModel(
                TEST_NOTIFICATION_ULID,
                TEST_NOTIFICATION_RECIPIENT_ID,
                TEST_NOTIFICATION_ACTOR_ID,
                TEST_NOTIFICATION_ACTOR_NICKNAME,
                false,
                NotificationActionType.COMMENT_ADDED,
                NotificationStatusType.UNREAD,
                TEST_NOTIFICATION_POST_ULID,
                TEST_NOTIFICATION_COMMENT_PATH_DEPTH3,
                TEST_NOTIFICATION_COMMENT_PREVIEW,
                createdAt
        );

        // when
        NotificationResponse result = notificationMapper.toNotificationResponse(readModel);

        // then
        assertEquals(result.ulid(), readModel.ulid());
        assertEquals(result.actorId(), readModel.actorId());
        assertEquals(result.actorNickname(), readModel.actorNickname());
        assertEquals(result.action(), readModel.action().name());
        assertEquals(result.status(), readModel.status().getValue());
        assertEquals(result.postUlid(), readModel.postUlid());
        assertEquals(result.commentPath(), readModel.commentPath());
        assertEquals("comment", result.contentType());
        assertEquals(result.contentPreview(), readModel.contentPreview());
        assertEquals(result.createdAt(), createdAt);
    }

    @Test
    @DisplayName("탈퇴한 행위자의 알림으로 행위자의 식별자가 없고 닉네임이 대체된 NotificationResponse 반환하기")
    void testToNotificationResponse_givenWithdrawnActor_willReturnResponse() {
        // given
        NotificationReadModel readModel = new NotificationReadModel(
                TEST_NOTIFICATION_ULID,
                TEST_NOTIFICATION_RECIPIENT_ID,
                TEST_NOTIFICATION_ACTOR_ID,
                TEST_NOTIFICATION_ACTOR_NICKNAME,
                true,
                NotificationActionType.COMMENT_ADDED,
                NotificationStatusType.UNREAD,
                TEST_NOTIFICATION_POST_ULID,
                TEST_NOTIFICATION_COMMENT_PATH_DEPTH3,
                TEST_NOTIFICATION_COMMENT_PREVIEW,
                LocalDateTime.now()
        );

        // when
        NotificationResponse result = notificationMapper.toNotificationResponse(readModel);

        // then
        assertNull(result.actorId());
        assertEquals(WITHDRAWN_MEMBER_DISPLAY_NICKNAME, result.actorNickname());
        assertTrue(result.actorIsWithdrawn());
        assertEquals(result.contentPreview(), readModel.contentPreview());
    }

    @Test
    @DisplayName("POST_LIKED인 경우 contentType은 post로 반환하기")
    void testToNotificationResponse_givenPostLikedReadModel_willReturnPostContentType() {
        // given
        LocalDateTime createdAt = LocalDateTime.now();
        NotificationReadModel readModel = new NotificationReadModel(
                TEST_NOTIFICATION_ULID,
                TEST_NOTIFICATION_RECIPIENT_ID,
                TEST_NOTIFICATION_ACTOR_ID,
                TEST_NOTIFICATION_ACTOR_NICKNAME,
                false,
                NotificationActionType.POST_LIKED,
                NotificationStatusType.READ,
                TEST_NOTIFICATION_POST_ULID,
                null,
                TEST_NOTIFICATION_POST_PREVIEW,
                createdAt
        );

        // when
        NotificationResponse result = notificationMapper.toNotificationResponse(readModel);

        // then
        assertEquals(result.ulid(), readModel.ulid());
        assertEquals(result.actorId(), readModel.actorId());
        assertEquals(result.actorNickname(), readModel.actorNickname());
        assertEquals(result.action(), readModel.action().name());
        assertEquals(result.status(), readModel.status().getValue());
        assertEquals(result.postUlid(), readModel.postUlid());
        assertNull(result.commentPath());
        assertEquals("post", result.contentType());
        assertEquals(result.contentPreview(), readModel.contentPreview());
        assertEquals(result.createdAt(), createdAt);
    }

    @Test
    @DisplayName("toPostNotification으로 게시글 Notification 변환")
    void testToPostNotification_givenValue_willReturnNotification() {
        // when
        Notification result = notificationMapper.toPostNotification(testRecipientId, testActor, testNotificationActionPostLiked, testPostId, testPostContentPreview);

        // then
        assertEquals(testRecipientId, result.getRecipientId());
        assertEquals(testActor, result.getActor());
        assertEquals(testNotificationActionPostLiked, result.getAction());
        assertEquals(result.getStatus(), NotificationStatus.unread());
        assertEquals(testPostId, result.getPostId());
        assertNull(result.getCommentPath());
        assertEquals(testPostContentPreview, result.getContentPreview());
        assertNotNull(result.getCreatedAt());
    }

    @Test
    @DisplayName("toCommentNotification으로 댓글 Notification 변환")
    void testToCommentNotification_givenValue_willReturnNotification() {
        // when
        Notification result = notificationMapper.toCommentNotification(testRecipientId, testActor, testNotificationActionCommentLiked, testPostId, testCommentPath, testCommentContentPreview);

        // then
        assertEquals(testRecipientId, result.getRecipientId());
        assertEquals(testActor, result.getActor());
        assertEquals(testNotificationActionCommentLiked, result.getAction());
        assertEquals(result.getStatus(), NotificationStatus.unread());
        assertEquals(testPostId, result.getPostId());
        assertEquals(testCommentPath, result.getCommentPath());
        assertEquals(testCommentContentPreview, result.getContentPreview());
        assertNotNull(result.getCreatedAt());
    }

}