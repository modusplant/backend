package kr.modusplant.domains.notification.adapter.listener;

import kr.modusplant.domains.comment.common.util.domain.event.CommentNotificationEventTestUtils;
import kr.modusplant.domains.member.common.util.domain.event.CommentLikeNotificationEventTestUtils;
import kr.modusplant.domains.member.common.util.domain.event.PostLikeNotificationEventTestUtils;
import kr.modusplant.domains.notification.adapter.controller.NotificationController;
import kr.modusplant.domains.notification.common.util.domain.aggregate.NotificationTestUtils;
import kr.modusplant.domains.notification.domain.aggregate.Notification;
import kr.modusplant.domains.notification.usecase.port.messaging.NotificationSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.*;

class NotificationEventListenerTest implements PostLikeNotificationEventTestUtils, CommentLikeNotificationEventTestUtils, CommentNotificationEventTestUtils, NotificationTestUtils {
    private static final long TIMEOUT_MS = 1000L;

    private final NotificationController notificationController = Mockito.mock(NotificationController.class);
    private final Semaphore notificationSemaphore = Mockito.mock(Semaphore.class);
    private final NotificationSender notificationSender = Mockito.mock(NotificationSender.class);
    private final NotificationEventListener notificationEventListener = new NotificationEventListener(
            notificationController, notificationSemaphore, notificationSender);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(notificationEventListener, "timeoutMs", TIMEOUT_MS);
    }

    @Test
    @DisplayName("게시글 좋아요 이벤트로 handlePostLikeNotification 호출 시 활동 수행")
    void testHandlePostLikeNotification_givenPostLikeEvent_willProcessAction() throws InterruptedException {
        // given
        Notification notification = createPostLikedUnreadNotification(LocalDateTime.now());
        given(notificationSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);
        given(notificationController.createPostLikeNotification(testPostLikeEvent)).willReturn(List.of(notification));

        // when
        notificationEventListener.handlePostLikeNotification(testPostLikeEvent);

        // then
        verify(notificationController, times(1)).createPostLikeNotification(testPostLikeEvent);
        verify(notificationSemaphore, times(1)).release();
        verify(notificationSender, times(1)).send(notification);
    }

    @Test
    @DisplayName("댓글 좋아요 이벤트로 handleCommentLikeNotification 호출 시 활동 수행")
    void testHandleCommentLikeNotification_givenCommentLikeEvent_willProcessAction() throws InterruptedException {
        // given
        Notification notification = createCommentLikedUnreadNotification(LocalDateTime.now());
        given(notificationSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);
        given(notificationController.createCommentLikeNotification(testCommentLikeEvent)).willReturn(List.of(notification));

        // when
        notificationEventListener.handleCommentLikeNotification(testCommentLikeEvent);

        // then
        verify(notificationController, times(1)).createCommentLikeNotification(testCommentLikeEvent);
        verify(notificationSemaphore, times(1)).release();
        verify(notificationSender, times(1)).send(notification);
    }

    @Test
    @DisplayName("댓글 추가 이벤트로 handleCommentNotification 호출 시 활동 수행")
    void testHandleCommentNotification_givenCommentRegisterEvent_willProcessAction() throws InterruptedException {
        // given
        Notification notification = createCommentAddedUnreadNotification(LocalDateTime.now());
        given(notificationSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);
        given(notificationController.createCommentNotification(testCommentRegisterEvent)).willReturn(List.of(notification));

        // when
        notificationEventListener.handleCommentNotification(testCommentRegisterEvent);

        // then
        verify(notificationController, times(1)).createCommentNotification(testCommentRegisterEvent);
        verify(notificationSemaphore, times(1)).release();
        verify(notificationSender, times(1)).send(notification);
    }

    @Test
    @DisplayName("세마포어 획득 시간 초과 시 handlePostLikeNotification 호출로 활동 미수행")
    void testHandlePostLikeNotification_givenSemaphoreTimeout_willNotProcessAction() throws InterruptedException {
        // given
        given(notificationSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(false);

        // when
        notificationEventListener.handlePostLikeNotification(testPostLikeEvent);

        // then
        verify(notificationController, never()).createPostLikeNotification(any());
        verify(notificationSemaphore, never()).release();
        verify(notificationSender, never()).send(any());
    }

    @Test
    @DisplayName("알림 생성 중 예외 발생 시 handlePostLikeNotification 호출로 세마포어 반환")
    void testHandlePostLikeNotification_givenException_willReleaseSemaphore() throws InterruptedException {
        // given
        given(notificationSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);
        given(notificationController.createPostLikeNotification(any())).willThrow(new RuntimeException("Fail"));

        // when
        assertDoesNotThrow(() -> notificationEventListener.handlePostLikeNotification(testPostLikeEvent));

        // then
        verify(notificationController, times(1)).createPostLikeNotification(any());
        verify(notificationSemaphore, times(1)).release();
        verify(notificationSender, never()).send(any());
    }

    @Test
    @DisplayName("세마포어 대기 중 인터럽트 발생 시 handlePostLikeNotification 호출로 활동 미수행")
    void testHandlePostLikeNotification_givenInterrupt_willNotProcessAction() throws InterruptedException {
        // given
        given(notificationSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willThrow(new InterruptedException());

        // when
        notificationEventListener.handlePostLikeNotification(testPostLikeEvent);

        // then
        assertTrue(Thread.interrupted());
        verify(notificationController, never()).createPostLikeNotification(any());
        verify(notificationSemaphore, never()).release();
        verify(notificationSender, never()).send(any());
    }

    @Test
    @DisplayName("저장된 알림으로 handlePostLikeNotification 호출 시 세마포어 반환 후 전송")
    void testHandlePostLikeNotification_givenSavedNotification_willSendAfterRelease() throws InterruptedException {
        // given
        Notification notification = createPostLikedUnreadNotification(LocalDateTime.now());
        given(notificationSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);
        given(notificationController.createPostLikeNotification(testPostLikeEvent)).willReturn(List.of(notification));

        // when
        notificationEventListener.handlePostLikeNotification(testPostLikeEvent);

        // then
        InOrder inOrder = inOrder(notificationSemaphore, notificationSender);
        inOrder.verify(notificationSemaphore).release();
        inOrder.verify(notificationSender).send(notification);
    }

    @Test
    @DisplayName("한 알림의 전송 실패 시 handleCommentNotification 호출로 나머지 알림 전송")
    void testHandleCommentNotification_givenSendFailure_willSendRemaining() throws InterruptedException {
        // given
        Notification replyNotification = createCommentReplyAddedUnreadNotification(LocalDateTime.now());
        Notification commentNotification = createCommentAddedUnreadNotification(LocalDateTime.now());
        given(notificationSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);
        given(notificationController.createCommentNotification(testCommentRegisterEvent))
                .willReturn(List.of(replyNotification, commentNotification));
        willThrow(new RuntimeException("Fail")).given(notificationSender).send(same(replyNotification));

        // when
        assertDoesNotThrow(() -> notificationEventListener.handleCommentNotification(testCommentRegisterEvent));

        // then
        verify(notificationSender, times(1)).send(same(replyNotification));
        verify(notificationSender, times(1)).send(same(commentNotification));
    }
}