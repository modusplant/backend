package kr.modusplant.domains.notification.adapter.controller;

import kr.modusplant.domains.comment.common.util.domain.event.CommentNotificationEventTestUtils;
import kr.modusplant.domains.member.common.util.domain.event.CommentLikeNotificationEventTestUtils;
import kr.modusplant.domains.member.common.util.domain.event.PostLikeNotificationEventTestUtils;
import kr.modusplant.domains.notification.adapter.mapper.NotificationMapperImpl;
import kr.modusplant.domains.notification.common.util.domain.aggregate.NotificationTestUtils;
import kr.modusplant.domains.notification.common.util.usecase.record.NotificationReadModelTestUtils;
import kr.modusplant.domains.notification.common.util.usecase.response.NotificationResponseTestUtils;
import kr.modusplant.domains.notification.domain.aggregate.Notification;
import kr.modusplant.domains.notification.domain.vo.ActorId;
import kr.modusplant.domains.notification.domain.vo.RecipientId;
import kr.modusplant.domains.notification.usecase.port.mapper.NotificationMapper;
import kr.modusplant.domains.notification.usecase.port.repository.*;
import kr.modusplant.domains.notification.usecase.record.NotificationPreview;
import kr.modusplant.domains.notification.usecase.record.NotificationReadModel;
import kr.modusplant.domains.notification.usecase.response.CursorPageResponse;
import kr.modusplant.domains.notification.usecase.response.NotificationResponse;
import kr.modusplant.shared.kernel.Nickname;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static kr.modusplant.domains.notification.common.constant.NotificationConstant.TEST_NOTIFICATION_RECIPIENT_ID;
import static kr.modusplant.domains.notification.common.constant.NotificationConstant.TEST_NOTIFICATION_ULID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

class NotificationControllerTest implements NotificationTestUtils, NotificationReadModelTestUtils, NotificationResponseTestUtils, PostLikeNotificationEventTestUtils, CommentNotificationEventTestUtils, CommentLikeNotificationEventTestUtils {
    private final NotificationMapper notificationMapper = new NotificationMapperImpl();
    private final NotificationRepository notificationRepository = Mockito.mock(NotificationRepository.class);
    private final NotificationQueryRepository notificationQueryRepository = Mockito.mock(NotificationQueryRepository.class);
    private final PostInfoRepository postInfoRepository = Mockito.mock(PostInfoRepository.class);
    private final CommentInfoRepository commentInfoRepository = Mockito.mock(CommentInfoRepository.class);
    private final MemberInfoRepository memberInfoRepository = Mockito.mock(MemberInfoRepository.class);
    private final NotificationController notificationController = new NotificationController(
            notificationMapper, notificationRepository, notificationQueryRepository, postInfoRepository, commentInfoRepository, memberInfoRepository
    );

    @Nested
    @DisplayName("알림함 로직 테스트")
    class NotificationsTests {

        @Test
        @DisplayName("상태와 커서로 CursorPageResponse 반환")
        void testGetNotifications_givenStatusAndCursor_willReturnCursorPageResponse() {
            // given
            int size = 10;
            List<NotificationReadModel> readModels = List.of(TEST_POST_LIKED_READ_NOTIFICATION_UNREAD_MODEL);
            given(notificationQueryRepository.findByStatusWithCursor(testNotificationStatusUnread, testRecipientId, testNotificationId, size)).willReturn(readModels);

            // when
            CursorPageResponse<NotificationResponse> result = notificationController.getNotifications(testNotificationStatusUnread.getStatus(), testRecipientId.getValue(), TEST_NOTIFICATION_ULID, size);

            // then
            assertThat(result).isNotNull();
            assertThat(result.notifications()).hasSize(1);
            assertThat(result.notifications().getFirst().ulid()).isEqualTo(TEST_POST_LIKED_READ_NOTIFICATION_UNREAD_MODEL.ulid());
            assertThat(result.nextUlid()).isNull();
            assertThat(result.hasNext()).isFalse();

            verify(notificationQueryRepository).findByStatusWithCursor(testNotificationStatusUnread, testRecipientId, testNotificationId, size);
        }

        @Test
        @DisplayName("상태와 커서 없이 CursorPageResponse 반환")
        void testGetNotifications_givenNullStatusAndNullCursor_willReturnCursorPageResponse() {
            // given
            int size = 10;
            given(notificationQueryRepository.findByStatusWithCursor(null, testRecipientId, null, size))
                    .willReturn(List.of(TEST_POST_LIKED_READ_NOTIFICATION_UNREAD_MODEL));

            // when
            CursorPageResponse<NotificationResponse> result = notificationController.getNotifications(null, testRecipientId.getValue(), null, size);

            // then
            assertThat(result.notifications()).hasSize(1);
        }

        @Test
        @DisplayName("알림 단건 읽음 처리 활동 수행")
        void testReadNotification_givenNotificationIdAndMemberUuid_willProcessAction() {

            // when
            notificationController.readNotification(testNotificationId.getValue(), testRecipientId.getValue());

            // then
            verify(notificationRepository).markAsRead(testNotificationId,testRecipientId);
        }

        @Test
        @DisplayName("알림 전체 읽음 처리 활동 수행")
        void testReadAllNotifications_givenMemberUuid_willProcessAction() {
            // when
            notificationController.readAllNotifications(testRecipientId.getValue());

            // then
            verify(notificationRepository).markAllAsRead(testRecipientId);
        }

        @Test
        @DisplayName("읽지 않은 알림 개수 Long 반환")
        void testCountUnreadNotifications_givenMemberUuid_willReturnLong() {
            // given
            Long expectedCount = 7L;
            given(notificationRepository.countByRecipientIdAndStatus(testRecipientId, testNotificationStatusUnread)).willReturn(expectedCount);

            // when
            Long result = notificationController.countUnreadNotifications(testRecipientId.getValue());

            // then
            assertThat(result).isEqualTo(expectedCount);
            verify(notificationRepository).countByRecipientIdAndStatus(testRecipientId, testNotificationStatusUnread);
        }
    }

    @Nested
    @DisplayName("알림 생성 테스트")
    class CreateNotificationTests {

        @Test
        @DisplayName("타인 좋아요 시 저장한 알림 반환")
        void testCreatePostLikeNotification_givenOtherUserLike_willProcessAction() {
            // given
            NotificationPreview preview = new NotificationPreview(TEST_NOTIFICATION_RECIPIENT_ID, "게시글 제목");

            given(postInfoRepository.getNotificationPreviewByPostId(any())).willReturn(preview);
            given(memberInfoRepository.getNicknameByActorId(ActorId.fromUuid(testPostLikeEvent.getMemberId()))).willReturn(Nickname.create("ActorNickname"));
            given(notificationRepository.saveWithLimit(any(), anyInt())).willAnswer(invocation -> invocation.getArgument(0));

            // when
            List<Notification> savedNotifications = notificationController.createPostLikeNotification(testPostLikeEvent);

            // then
            verify(notificationRepository, times(1)).saveWithLimit(any(), eq(50));
            assertThat(savedNotifications).hasSize(1);
        }

        @Test
        @DisplayName("게시글 저자가 탈퇴했을 때 알림 미생성 활동 수행")
        void testCreatePostLikeNotification_givenWithdrawnRecipient_willProcessAction() {
            // given
            NotificationPreview preview = new NotificationPreview(TEST_NOTIFICATION_RECIPIENT_ID, "게시글 제목");

            given(postInfoRepository.getNotificationPreviewByPostId(any())).willReturn(preview);
            given(memberInfoRepository.isWithdrawn(testRecipientId)).willReturn(true);

            // when
            List<Notification> savedNotifications = notificationController.createPostLikeNotification(testPostLikeEvent);

            // then
            verify(notificationRepository, never()).saveWithLimit(any(), anyInt());
            assertThat(savedNotifications).isEmpty();
        }

        @Test
        @DisplayName("좋아요를 누른 회원이 탈퇴했을 때 알림 미생성 활동 수행")
        void testCreatePostLikeNotification_givenWithdrawnActor_willProcessAction() {
            // given
            NotificationPreview preview = new NotificationPreview(TEST_NOTIFICATION_RECIPIENT_ID, "게시글 제목");

            given(postInfoRepository.getNotificationPreviewByPostId(any())).willReturn(preview);
            given(memberInfoRepository.isWithdrawn(ActorId.fromUuid(testPostLikeEvent.getMemberId()))).willReturn(true);

            // when
            List<Notification> savedNotifications = notificationController.createPostLikeNotification(testPostLikeEvent);

            // then
            verify(notificationRepository, never()).saveWithLimit(any(), anyInt());
            assertThat(savedNotifications).isEmpty();
        }

        @Test
        @DisplayName("본인 좋아요 시 알림 미생성 활동 수행")
        void testCreatePostLikeNotification_givenSelfLike_willProcessAction() {
            // given
            NotificationPreview preview = new NotificationPreview(testPostLikeEvent.getMemberId(), "내 게시글 제목");

            given(postInfoRepository.getNotificationPreviewByPostId(any())).willReturn(preview);

            // when
            List<Notification> savedNotifications = notificationController.createPostLikeNotification(testPostLikeEvent);

            // then
            verify(notificationRepository, never()).saveWithLimit(any(), anyInt());
            assertThat(savedNotifications).isEmpty();
        }

        @Test
        @DisplayName("게시글 작성자 null일 때 알림 미생성 활동 수행")
        void testCreatePostLikeNotification_givenNullAuthor_willProcessAction() {
            // given
            NotificationPreview preview = new NotificationPreview(null, "게시글 제목");

            given(postInfoRepository.getNotificationPreviewByPostId(any())).willReturn(preview);

            // when
            List<Notification> savedNotifications = notificationController.createPostLikeNotification(testPostLikeEvent);

            // then
            verify(notificationRepository, never()).saveWithLimit(any(), anyInt());
            assertThat(savedNotifications).isEmpty();
        }

        @Test
        @DisplayName("타인 댓글 좋아요 시 저장한 알림 반환")
        void testCreateCommentLikeNotification_givenOtherUserLike_willProcessAction() {
            // given
            NotificationPreview preview = new NotificationPreview(TEST_NOTIFICATION_RECIPIENT_ID, "댓글 내용 프리뷰");

            given(commentInfoRepository.getNotificationPreviewByPostIdAndCommentPath(any(), any())).willReturn(preview);
            given(memberInfoRepository.getNicknameByActorId(ActorId.fromUuid(testCommentLikeEvent.getMemberId()))).willReturn(Nickname.create("ActorNickname"));
            given(notificationRepository.saveWithLimit(any(), anyInt())).willAnswer(invocation -> invocation.getArgument(0));

            // when
            List<Notification> savedNotifications = notificationController.createCommentLikeNotification(testCommentLikeEvent);

            // then
            verify(notificationRepository, times(1)).saveWithLimit(any(), eq(50));
            assertThat(savedNotifications).hasSize(1);
        }

        @Test
        @DisplayName("본인 댓글 좋아요 시 알림 미생성 활동 수행")
        void testCreateCommentLikeNotification_givenSelfLike_willProcessAction() {
            // given
            NotificationPreview preview = new NotificationPreview(testCommentLikeEvent.getMemberId(), "내 댓글 내용");

            given(commentInfoRepository.getNotificationPreviewByPostIdAndCommentPath(any(), any())).willReturn(preview);

            // when
            List<Notification> savedNotifications = notificationController.createCommentLikeNotification(testCommentLikeEvent);

            // then
            verify(notificationRepository, never()).saveWithLimit(any(), anyInt());
            assertThat(savedNotifications).isEmpty();
        }

        @Test
        @DisplayName("댓글 작성자 null일 때 알림 미생성 활동 수행")
        void testCreateCommentLikeNotification_givenNullAuthor_willProcessAction() {
            // given
            NotificationPreview preview = new NotificationPreview(null, "댓글 내용");

            given(commentInfoRepository.getNotificationPreviewByPostIdAndCommentPath(any(), any())).willReturn(preview);

            // when
            List<Notification> savedNotifications = notificationController.createCommentLikeNotification(testCommentLikeEvent);

            // then
            verify(notificationRepository, never()).saveWithLimit(any(), anyInt());
            assertThat(savedNotifications).isEmpty();
        }

        @Test
        @DisplayName("댓글 좋아요를 누른 회원이 탈퇴했을 때 알림 미생성 활동 수행")
        void testCreateCommentLikeNotification_givenWithdrawnActor_willProcessAction() {
            // given
            NotificationPreview preview = new NotificationPreview(TEST_NOTIFICATION_RECIPIENT_ID, "댓글 내용");

            given(commentInfoRepository.getNotificationPreviewByPostIdAndCommentPath(any(), any())).willReturn(preview);
            given(memberInfoRepository.isWithdrawn(ActorId.fromUuid(testCommentLikeEvent.getMemberId()))).willReturn(true);

            // when
            List<Notification> savedNotifications = notificationController.createCommentLikeNotification(testCommentLikeEvent);

            // then
            verify(notificationRepository, never()).saveWithLimit(any(), anyInt());
            assertThat(savedNotifications).isEmpty();
        }

        @Test
        @DisplayName("댓글 저자가 탈퇴했을 때 알림 미생성 활동 수행")
        void testCreateCommentNotification_givenWithdrawnActor_willProcessAction() {
            // given
            given(memberInfoRepository.isWithdrawn(ActorId.fromUuid(testCommentRegisterEvent.getAuthorId()))).willReturn(true);

            // when
            List<Notification> savedNotifications = notificationController.createCommentNotification(testCommentRegisterEvent);

            // then
            verify(notificationRepository, never()).saveWithLimit(any(), anyInt());
            assertThat(savedNotifications).isEmpty();
        }

        @Test
        @DisplayName("일반 댓글 시 저장한 게시글 작성자 알림 반환")
        void testCreateCommentNotification_givenNormalComment_willProcessAction() {
            // given
            given(memberInfoRepository.getNicknameByActorId(ActorId.fromUuid(testCommentRegisterEvent.getAuthorId()))).willReturn(Nickname.create("ActorName"));
            given(postInfoRepository.getAuthorIdByPostId(any())).willReturn(Optional.of(testRecipientId));
            given(notificationRepository.saveWithLimit(any(), anyInt())).willAnswer(invocation -> invocation.getArgument(0));

            // when
            List<Notification> savedNotifications = notificationController.createCommentNotification(testCommentRegisterEvent);

            // then
            verify(notificationRepository, times(1)).saveWithLimit(any(), eq(50));
            assertThat(savedNotifications).hasSize(1);
        }

        @Test
        @DisplayName("상위 댓글·게시글 작성자가 없을 때 알림 미생성 활동 수행")
        void testCreateCommentNotification_givenEmptyAuthors_willProcessAction() {
            // given
            given(memberInfoRepository.getNicknameByActorId(ActorId.fromUuid(testCommentReplyNotificationEvent.getAuthorId()))).willReturn(Nickname.create("ActorName"));
            given(postInfoRepository.getAuthorIdByPostId(any())).willReturn(Optional.empty());
            given(commentInfoRepository.getAuthorIdByPostIdAndCommentPath(any(), any())).willReturn(Optional.empty());

            // when
            List<Notification> savedNotifications = notificationController.createCommentNotification(testCommentReplyNotificationEvent);

            // then
            verify(notificationRepository, never()).saveWithLimit(any(), anyInt());
            assertThat(savedNotifications).isEmpty();
        }

        @Test
        @DisplayName("본인 게시글에 본인 댓글 시 알림 미생성 활동 수행")
        void testCreateCommentNotification_givenSelfComment_willProcessAction() {
            // given
            UUID sameMember = testCommentRegisterEvent.getAuthorId();

            given(memberInfoRepository.getNicknameByActorId(ActorId.fromUuid(sameMember))).willReturn(Nickname.create("MyNickname"));
            given(postInfoRepository.getAuthorIdByPostId(any())).willReturn(Optional.of(RecipientId.fromUuid(sameMember)));

            // when
            List<Notification> savedNotifications = notificationController.createCommentNotification(testCommentRegisterEvent);

            // then
            // 알림 저장이 일어나지 않아야 함
            verify(notificationRepository, never()).saveWithLimit(any(), anyInt());
            assertThat(savedNotifications).isEmpty();
        }

        @Test
        @DisplayName("대댓글 시 저장한 상위 댓글·게시글 작성자 알림 반환")
        void testCreateCommentNotification_givenReplyToOther_willProcessAction() {
            // given
            RecipientId postAuthorId = RecipientId.fromUuid(UUID.randomUUID());
            RecipientId parentCommentAuthorId = RecipientId.fromUuid(UUID.randomUUID());

            given(memberInfoRepository.getNicknameByActorId(ActorId.fromUuid(testCommentReplyNotificationEvent.getAuthorId()))).willReturn(Nickname.create("ActorName"));
            given(postInfoRepository.getAuthorIdByPostId(any())).willReturn(Optional.of(postAuthorId));
            given(commentInfoRepository.getAuthorIdByPostIdAndCommentPath(any(), any())).willReturn(Optional.of(parentCommentAuthorId));
            given(notificationRepository.saveWithLimit(any(), anyInt())).willAnswer(invocation -> invocation.getArgument(0));

            // when
            List<Notification> savedNotifications = notificationController.createCommentNotification(testCommentReplyNotificationEvent);

            // then
            verify(notificationRepository, times(2)).saveWithLimit(any(), eq(50));
            assertThat(savedNotifications).hasSize(2);
        }

        @Test
        @DisplayName("게시글 작성자가 상위 댓글 작성자일 때 저장한 알림 1개 반환")
        void testCreateCommentNotification_givenPostAuthorIsParentAuthor_willProcessAction() {
            // given
            given(memberInfoRepository.getNicknameByActorId(ActorId.fromUuid(testCommentReplyNotificationEvent.getAuthorId()))).willReturn(Nickname.create("ActorName"));
            given(postInfoRepository.getAuthorIdByPostId(any())).willReturn(Optional.of(testRecipientId));
            given(commentInfoRepository.getAuthorIdByPostIdAndCommentPath(any(), any())).willReturn(Optional.of(testRecipientId));
            given(notificationRepository.saveWithLimit(any(), anyInt())).willAnswer(invocation -> invocation.getArgument(0));

            // when
            List<Notification> savedNotifications = notificationController.createCommentNotification(testCommentReplyNotificationEvent);

            // then
            verify(notificationRepository, times(1)).saveWithLimit(any(), eq(50));
            assertThat(savedNotifications).hasSize(1);
        }

        @Test
        @DisplayName("본인 댓글에 본인 대댓글 시 상위 작성자 알림 미생성 활동 수행")
        void testCreateCommentNotification_givenSelfReply_willProcessAction() {
            // given
            UUID sameMember = testCommentReplyNotificationEvent.getAuthorId();

            given(memberInfoRepository.getNicknameByActorId(ActorId.fromUuid(sameMember))).willReturn(Nickname.create("MyNickname"));
            given(commentInfoRepository.getAuthorIdByPostIdAndCommentPath(any(), any())).willReturn(Optional.of(RecipientId.fromUuid(sameMember)));
            given(postInfoRepository.getAuthorIdByPostId(any())).willReturn(Optional.of(RecipientId.fromUuid(UUID.randomUUID())));
            given(notificationRepository.saveWithLimit(any(), anyInt())).willAnswer(invocation -> invocation.getArgument(0));

            // when
            List<Notification> savedNotifications = notificationController.createCommentNotification(testCommentReplyNotificationEvent);

            // then
            verify(notificationRepository, times(1)).saveWithLimit(any(), anyInt());
            assertThat(savedNotifications).hasSize(1);
        }
    }


}