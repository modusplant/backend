package kr.modusplant.domains.notification.framework.inbound.web.listener;

import kr.modusplant.domains.comment.common.util.domain.event.CommentNotificationEventTestUtils;
import kr.modusplant.domains.member.common.util.domain.event.CommentLikeNotificationEventTestUtils;
import kr.modusplant.domains.member.common.util.domain.event.PostLikeNotificationEventTestUtils;
import kr.modusplant.domains.notification.adapter.controller.NotificationController;
import kr.modusplant.domains.notification.common.util.domain.aggregate.NotificationTestUtils;
import kr.modusplant.domains.notification.domain.aggregate.Notification;
import kr.modusplant.domains.notification.framework.outbound.messaging.FcmSender;
import kr.modusplant.infrastructure.semaphore.SemaphoreHolder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationEventListenerTest implements PostLikeNotificationEventTestUtils, CommentLikeNotificationEventTestUtils, CommentNotificationEventTestUtils, NotificationTestUtils {
    @Mock
    private NotificationController notificationController;

    @Mock
    private Semaphore notificationSemaphore;

    @Mock
    private FcmSender fcmSender;

    @InjectMocks
    private NotificationEventListener notificationEventListener;

    @BeforeEach
    void setUp() {
        new SemaphoreHolder(notificationSemaphore, mock(Semaphore.class));
        ReflectionTestUtils.setField(notificationEventListener, "timeoutMs", 1000L);
    }

    @Test
    @DisplayName("게시글 좋아요 이벤트 수신 시 컨트롤러가 저장한 알림을 FCM으로 전송한다")
    void handlePostLikeNotification_shouldSendSavedNotifications() throws InterruptedException {
        // given
        Notification notification = createPostLikedUnreadNotification(LocalDateTime.now());
        given(notificationSemaphore.tryAcquire(anyLong(), any(TimeUnit.class))).willReturn(true);
        given(notificationController.createPostLikeNotification(testPostLikeEvent)).willReturn(List.of(notification));

        // when
        notificationEventListener.handlePostLikeNotification(testPostLikeEvent);

        // then
        verify(notificationController, times(1)).createPostLikeNotification(testPostLikeEvent);
        verify(notificationSemaphore, times(1)).release();
        verify(fcmSender, times(1)).send(notification);
    }

    @Test
    @DisplayName("댓글 좋아요 이벤트 수신 시 컨트롤러가 저장한 알림을 FCM으로 전송한다")
    void handleCommentLikeNotification_shouldSendSavedNotifications() throws InterruptedException {
        // given
        Notification notification = createCommentLikedUnreadNotification(LocalDateTime.now());
        given(notificationSemaphore.tryAcquire(anyLong(), any(TimeUnit.class))).willReturn(true);
        given(notificationController.createCommentLikeNotification(testCommentLikeEvent)).willReturn(List.of(notification));

        // when
        notificationEventListener.handleCommentLikeNotification(testCommentLikeEvent);

        // then
        verify(notificationController, times(1)).createCommentLikeNotification(testCommentLikeEvent);
        verify(notificationSemaphore, times(1)).release();
        verify(fcmSender, times(1)).send(notification);
    }

    @Test
    @DisplayName("댓글 추가 이벤트 수신 시 컨트롤러가 저장한 알림을 FCM으로 전송한다")
    void handleCommentNotification_shouldSendSavedNotifications() throws InterruptedException {
        // given
        Notification notification = createCommentAddedUnreadNotification(LocalDateTime.now());
        given(notificationSemaphore.tryAcquire(anyLong(), any(TimeUnit.class))).willReturn(true);
        given(notificationController.createCommentNotification(testCommentRegisterEvent)).willReturn(List.of(notification));

        // when
        notificationEventListener.handleCommentNotification(testCommentRegisterEvent);

        // then
        verify(notificationController, times(1)).createCommentNotification(testCommentRegisterEvent);
        verify(notificationSemaphore, times(1)).release();
        verify(fcmSender, times(1)).send(notification);
    }

    @Test
    @DisplayName("세마포어 획득에 실패(Bulkhead 작동)하면 컨트롤러 메서드를 호출하지 않고 스킵한다")
    void handlePostLikeNotification_whenSemaphoreFull_shouldSkip() throws InterruptedException {
        // given
        given(notificationSemaphore.tryAcquire(anyLong(), any(TimeUnit.class))).willReturn(false);

        // when
        notificationEventListener.handlePostLikeNotification(testPostLikeEvent);

        // then
        verify(notificationController, never()).createPostLikeNotification(any());
        verify(notificationSemaphore, never()).release();
        verify(fcmSender, never()).send(any());
    }

    @Test
    @DisplayName("컨트롤러 호출 중 예외가 발생해도 세마포어는 반드시 해제된다")
    void handlePostLikeNotification_whenException_shouldStillRelease() throws InterruptedException {
        // given
        given(notificationSemaphore.tryAcquire(anyLong(), any(TimeUnit.class))).willReturn(true);
        given(notificationController.createPostLikeNotification(any())).willThrow(new RuntimeException("Fail"));

        // when
        assertDoesNotThrow(() -> notificationEventListener.handlePostLikeNotification(testPostLikeEvent));

        // then
        verify(notificationController, times(1)).createPostLikeNotification(any());
        verify(notificationSemaphore, times(1)).release();
        verify(fcmSender, never()).send(any());
    }

    @Test
    @DisplayName("세마포어 대기 중 인터럽트 발생 시 로직을 중단한다")
    void handlePostLikeNotification_whenInterrupted_shouldStop() throws InterruptedException {
        // given
        given(notificationSemaphore.tryAcquire(anyLong(), any(TimeUnit.class))).willThrow(new InterruptedException());

        // when
        notificationEventListener.handlePostLikeNotification(testPostLikeEvent);

        // then
        verify(notificationController, never()).createPostLikeNotification(any());
    }

    @Test
    @DisplayName("FCM 전송은 세마포어 반환 후 수행한다")
    void handlePostLikeNotification_shouldSendAfterRelease() throws InterruptedException {
        // given
        Notification notification = createPostLikedUnreadNotification(LocalDateTime.now());
        given(notificationSemaphore.tryAcquire(anyLong(), any(TimeUnit.class))).willReturn(true);
        given(notificationController.createPostLikeNotification(testPostLikeEvent)).willReturn(List.of(notification));

        // when
        notificationEventListener.handlePostLikeNotification(testPostLikeEvent);

        // then
        InOrder inOrder = inOrder(notificationSemaphore, fcmSender);
        inOrder.verify(notificationSemaphore).release();
        inOrder.verify(fcmSender).send(notification);
    }

    @Test
    @DisplayName("한 알림의 FCM 전송이 실패해도 나머지 알림을 전송한다")
    void handleCommentNotification_whenSendFails_shouldSendRemaining() throws InterruptedException {
        // given
        Notification replyNotification = createCommentReplyAddedUnreadNotification(LocalDateTime.now());
        Notification commentNotification = createCommentAddedUnreadNotification(LocalDateTime.now());
        given(notificationSemaphore.tryAcquire(anyLong(), any(TimeUnit.class))).willReturn(true);
        given(notificationController.createCommentNotification(testCommentRegisterEvent))
                .willReturn(List.of(replyNotification, commentNotification));
        doThrow(new RuntimeException("Fail")).when(fcmSender).send(same(replyNotification));

        // when
        assertDoesNotThrow(() -> notificationEventListener.handleCommentNotification(testCommentRegisterEvent));

        // then
        verify(fcmSender, times(1)).send(same(replyNotification));
        verify(fcmSender, times(1)).send(same(commentNotification));
    }
}