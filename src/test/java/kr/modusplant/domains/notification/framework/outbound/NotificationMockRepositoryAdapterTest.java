package kr.modusplant.domains.notification.framework.outbound;

import kr.modusplant.domains.comment.framework.outbound.jpa.repository.CommentJpaRepository;
import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.member.framework.outbound.jpa.repository.MemberJpaRepository;
import kr.modusplant.domains.notification.common.util.domain.vo.CommentPathTestUtils;
import kr.modusplant.domains.notification.common.util.domain.vo.ContentPreviewTestUtils;
import kr.modusplant.domains.notification.common.util.domain.vo.NotificationActionTestUtils;
import kr.modusplant.domains.notification.common.util.domain.vo.PostIdTestUtils;
import kr.modusplant.domains.notification.common.util.domain.vo.RecipientIdTestUtils;
import kr.modusplant.domains.notification.framework.outbound.jpa.entity.NotificationEntity;
import kr.modusplant.domains.notification.framework.outbound.jpa.repository.NotificationJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class NotificationMockRepositoryAdapterTest implements
        RecipientIdTestUtils, NotificationActionTestUtils, PostIdTestUtils, CommentPathTestUtils, ContentPreviewTestUtils {
    private final NotificationJpaRepository notificationJpaRepository = Mockito.mock(NotificationJpaRepository.class);
    private final MemberJpaRepository memberJpaRepository = Mockito.mock(MemberJpaRepository.class);
    private final PostJpaRepository postJpaRepository = Mockito.mock(PostJpaRepository.class);
    private final CommentJpaRepository commentJpaRepository = Mockito.mock(CommentJpaRepository.class);
    private final NotificationMockRepositoryAdapter notificationMockRepositoryAdapter = new NotificationMockRepositoryAdapter(
            notificationJpaRepository, memberJpaRepository, postJpaRepository, commentJpaRepository);
    private final MemberEntity member = Mockito.mock(MemberEntity.class);

    @BeforeEach
    void setUp() {
        given(memberJpaRepository.findByUuid(testRecipientId.getValue())).willReturn(Optional.of(member));
    }

    @Test
    @DisplayName("게시글이 있으면 모의 알림 저장 수행")
    void testSaveMockNotification_givenExistingPost_willProcessSave() {
        // given
        given(postJpaRepository.existsByUlid(testPostId.getValue())).willReturn(true);

        // when
        notificationMockRepositoryAdapter.saveMockNotification(
                testRecipientId, testNotificationActionPostLiked, testPostId, null, testPostContentPreview);

        // then
        ArgumentCaptor<NotificationEntity> captor = ArgumentCaptor.forClass(NotificationEntity.class);
        verify(notificationJpaRepository).save(captor.capture());
        assertThat(captor.getValue().getPostUlid()).isEqualTo(testPostId.getValue());
        assertThat(captor.getValue().getCommentPath()).isNull();
    }

    @Test
    @DisplayName("좋아요를 받은 댓글이 없으면 예외 반환")
    void testSaveMockNotification_givenAbsentLikedComment_willThrowException() {
        // given
        given(postJpaRepository.existsByUlid(testPostId.getValue())).willReturn(true);
        given(commentJpaRepository.existsByPostUlidAndPath(testPostId.getValue(), testCommentPath.getPath())).willReturn(false);

        // when
        assertThrows(IllegalArgumentException.class, () -> notificationMockRepositoryAdapter.saveMockNotification(
                testRecipientId, testNotificationActionCommentLiked, testPostId, testCommentPath, testCommentContentPreview));

        // then
        verify(notificationJpaRepository, never()).save(any());
    }

    @Test
    @DisplayName("수신자의 모의 알림 삭제 수행")
    void testDeleteMockNotification_givenRecipientId_willProcessDelete() {
        // when
        notificationMockRepositoryAdapter.deleteMockNotification(testRecipientId);

        // then
        verify(notificationJpaRepository).deleteByRecipient(member);
    }
}
