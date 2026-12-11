package kr.modusplant.shared.framework.redis.listener;

import kr.modusplant.shared.library.redis.RedisEventListener;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.Arrays;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.member.common.util.domain.event.MemberWithdrawEventTestUtils.testMemberWithdrawEvent;
import static kr.modusplant.domains.member.common.util.domain.event.MemberWithdrawPublishedPostBatchEventTestUtils.testMemberWithdrawPublishedPostBatchEvent;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID_ARRAY;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class RedisEventListenerTest {
    private final StringRedisTemplate stringRedisTemplate = Mockito.mock(StringRedisTemplate.class);
    private final RedisEventListener redisEventListener = new RedisEventListener(stringRedisTemplate);

    @Test
    @DisplayName("회원 탈퇴 이벤트로 회원 검색 기록의 Redis 키 제거 활동 수행")
    void testHandleMemberSearchHistoryRemove_givenMemberWithdrawEvent_willRemoveRedisKey() {
        // given
        given(stringRedisTemplate.unlink(any(String.class))).willReturn(true);

        // when
        redisEventListener.handleMemberSearchHistoryRemove(testMemberWithdrawEvent);

        // then
        verify(stringRedisTemplate, times(1)).unlink("searchHistory:member:%s".formatted(MEMBER_BASIC_USER_UUID));
    }

    @Test
    @DisplayName("발행 게시글 일괄 이벤트로 게시글 조회수의 Redis 키 제거 활동 수행")
    void testHandlePostViewCountRemove_givenPublishedPostBatchEvent_willRemoveRedisKeys() {
        // when
        redisEventListener.handlePostViewCountRemove(testMemberWithdrawPublishedPostBatchEvent);

        // then
        verify(stringRedisTemplate, times(1)).unlink(
                Arrays.stream(TEST_POST_ULID_ARRAY).map("viewCount:comm_post:%s:view_count"::formatted).toList());
    }
}
