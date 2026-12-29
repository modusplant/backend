package kr.modusplant.domains.notification.framework.outbound;

import kr.modusplant.domains.member.framework.outbound.jpa.entity.MemberEntity;
import kr.modusplant.domains.notification.common.util.domain.aggregate.NotificationTestUtils;
import kr.modusplant.domains.notification.domain.vo.RecipientId;
import kr.modusplant.domains.notification.usecase.record.NotificationPreview;
import kr.modusplant.domains.post.framework.outbound.jpa.entity.PostEntity;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.notification.common.constant.NotificationConstant.TEST_NOTIFICATION_POST_PREVIEW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

class PostInfoRepositoryAdapterTest implements NotificationTestUtils {
    private final PostJpaRepository postJpaRepository = Mockito.mock(PostJpaRepository.class);
    private final PostInfoRepositoryAdapter postInfoRepositoryAdapter = new PostInfoRepositoryAdapter(postJpaRepository);

    @Nested
    @DisplayName("getAuthorIdByPostId 테스트")
    class GetCommentPostAuthorIdTests {

        @Test
        @DisplayName("유효한 게시글 ID로 작성자의 수신자 ID 반환")
        void testGetAuthorIdByPostId_givenValidPostId_willReturnRecipientId() {
            // given
            PostEntity postEntity = Mockito.mock(PostEntity.class);
            MemberEntity memberEntity = Mockito.mock(MemberEntity.class);

            given(postJpaRepository.findByUlid(testPostId.getValue())).willReturn(Optional.of(postEntity));
            given(postEntity.getAuthMember()).willReturn(memberEntity);
            given(memberEntity.getUuid()).willReturn(MEMBER_BASIC_USER_UUID);

            // when
            Optional<RecipientId> result = postInfoRepositoryAdapter.getAuthorIdByPostId(testPostId);

            // then
            assertThat(result).contains(RecipientId.fromUuid(MEMBER_BASIC_USER_UUID));
        }

        @Test
        @DisplayName("게시글 작성자가 없을 때 빈 Optional 반환")
        void testGetAuthorIdByPostId_givenNullAuthor_willReturnEmptyOptional() {
            // given
            PostEntity postEntity = Mockito.mock(PostEntity.class);

            given(postJpaRepository.findByUlid(testPostId.getValue())).willReturn(Optional.of(postEntity));
            given(postEntity.getAuthMember()).willReturn(null);

            // when & then
            assertThat(postInfoRepositoryAdapter.getAuthorIdByPostId(testPostId)).isEmpty();
        }
    }

    @Nested
    @DisplayName("getNotificationPreviewByPostId 테스트")
    class GetNotificationPreviewTests {
        @Test
        @DisplayName("유효한 게시글 ID로 읽기 모델 반환")
        void testGetNotificationPreviewByPostId_givenValidPostId_willReturnReadModel() {
            // given
            PostEntity postEntity = Mockito.mock(PostEntity.class);
            MemberEntity authorEntity = Mockito.mock(MemberEntity.class);

            given(postJpaRepository.findByUlid(testPostId.getValue())).willReturn(Optional.of(postEntity));
            given(postEntity.getAuthMember()).willReturn(authorEntity);
            given(authorEntity.getUuid()).willReturn(MEMBER_BASIC_USER_UUID);
            given(postEntity.getTitle()).willReturn(TEST_NOTIFICATION_POST_PREVIEW);

            // when
            NotificationPreview preview = postInfoRepositoryAdapter.getNotificationPreviewByPostId(testPostId);

            // then
            assertThat(preview.authorUuid()).isEqualTo(MEMBER_BASIC_USER_UUID);
            assertThat(preview.contentPreview()).isEqualTo(TEST_NOTIFICATION_POST_PREVIEW);
        }
    }
}