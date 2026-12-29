package kr.modusplant.domains.post.adapter.listener;

import kr.modusplant.domains.member.common.util.domain.event.MemberWithdrawEventTestUtils;
import kr.modusplant.domains.post.common.util.domain.event.PostDeleteEventTestUtils;
import kr.modusplant.domains.post.common.util.domain.vo.PostIdTestUtils;
import kr.modusplant.domains.post.usecase.port.repository.PostRecentlyViewRepository;
import kr.modusplant.domains.post.usecase.port.repository.PostViewCountRepository;
import kr.modusplant.domains.post.usecase.port.repository.PostViewLockRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;

class PostEventListenerTest implements MemberWithdrawEventTestUtils, PostDeleteEventTestUtils, PostIdTestUtils {
    private final PostRecentlyViewRepository postRecentlyViewRepository = Mockito.mock(PostRecentlyViewRepository.class);
    private final PostViewCountRepository postViewCountRepository = Mockito.mock(PostViewCountRepository.class);
    private final PostViewLockRepository postViewLockRepository = Mockito.mock(PostViewLockRepository.class);
    private final PostEventListener postEventListener =
            new PostEventListener(postRecentlyViewRepository, postViewCountRepository, postViewLockRepository);

    @Test
    @DisplayName("회원 탈퇴 이벤트로 회원의 최근 본 게시글 기록 제거 활동 수행")
    void testRemoveRecentlyViewedMemberRecords_givenMemberWithdrawEvent_willProcessAction() {
        // when
        postEventListener.removeRecentlyViewedMember(testMemberWithdrawEvent);

        // then
        verify(postRecentlyViewRepository).removeMemberFromAllPostView(MEMBER_BASIC_USER_UUID);
    }

    @Test
    @DisplayName("게시글 삭제 이벤트로 게시글의 캐시 제거 활동 수행")
    void testRemoveRecentlyViewedPost_givenPostDeleteEvent_willProcessAction() {
        // when
        postEventListener.removeRecentlyViewedPost(testPostDeleteEvent);

        // then
        verifyAllRemovals();
    }

    @Test
    @DisplayName("각 캐시의 제거가 실패해도 나머지 캐시 제거 활동 수행")
    void testRemoveRecentlyViewedPost_givenFailedRemovals_willProcessAction() {
        // given
        willThrow(new RuntimeException()).given(postRecentlyViewRepository).removePostsFromAllPostView(List.of(testPostId));
        willThrow(new RuntimeException()).given(postViewCountRepository).remove(testPostId);
        willThrow(new RuntimeException()).given(postViewLockRepository).removeAllByPostId(testPostId);

        // when & then
        assertThatCode(() -> postEventListener.removeRecentlyViewedPost(testPostDeleteEvent)).doesNotThrowAnyException();
        verifyAllRemovals();
    }

    private void verifyAllRemovals() {
        verify(postRecentlyViewRepository).removePostsFromAllPostView(List.of(testPostId));
        verify(postViewCountRepository).remove(testPostId);
        verify(postViewLockRepository).removeAllByPostId(testPostId);
    }
}
