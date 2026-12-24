package kr.modusplant.domains.post.adapter.listener;

import kr.modusplant.domains.member.common.util.domain.event.MemberWithdrawEventTestUtils;
import kr.modusplant.domains.post.usecase.port.repository.PostRecentlyViewRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static org.mockito.Mockito.verify;

class PostEventListenerTest implements MemberWithdrawEventTestUtils {
    private final PostRecentlyViewRepository postRecentlyViewRepository = Mockito.mock(PostRecentlyViewRepository.class);
    private final PostEventListener postEventListener = new PostEventListener(postRecentlyViewRepository);

    @Test
    @DisplayName("회원 탈퇴 이벤트로 회원의 최근 본 게시글 기록 제거 활동 수행")
    void testRemoveRecentlyViewedMemberRecords_givenMemberWithdrawEvent_willProcessAction() {
        // when
        postEventListener.removeRecentlyViewedMemberRecords(testMemberWithdrawEvent);

        // then
        verify(postRecentlyViewRepository).removeMemberFromAllPostView(MEMBER_BASIC_USER_UUID);
    }
}
