package kr.modusplant.shared.framework.redis.listener;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.Arrays;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.member.common.util.domain.event.MemberWithdrawEventTestUtils.testMemberWithdrawEvent;
import static kr.modusplant.domains.member.common.util.domain.event.MemberWithdrawEventTestUtils.testMemberWithdrawEventWithoutPublishedPosts;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID_ARRAY;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class RedisEventListenerTest {
    private final StringRedisTemplate stringRedisTemplate = Mockito.mock(StringRedisTemplate.class);
    private final RedisEventListener redisEventListener = new RedisEventListener(stringRedisTemplate);

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("회원 탈퇴 이벤트로 최근 본 게시글의 Redis 키 제거 활동 수행")
    void testHandleRecentlyViewPostRemove_givenMemberWithdrawEvent_willRemoveRedisKeys() {
        // given
        given(stringRedisTemplate.execute(any(RedisCallback.class))).willReturn(true);

        // when
        redisEventListener.handleRecentlyViewPostRemove(testMemberWithdrawEvent);

        // then
        verify(stringRedisTemplate, times(1)).execute(any(RedisCallback.class));
    }

    @Test
    @DisplayName("회원 탈퇴 이벤트로 회원의 최근 본 게시글 Redis 키 제거 활동 수행")
    void testHandleRecentlyViewMemberRemove_givenMemberWithdrawEvent_willRemoveRedisKey() {
        // given
        given(stringRedisTemplate.unlink(any(String.class))).willReturn(true);

        // when
        redisEventListener.handleRecentlyViewMemberRemove(testMemberWithdrawEvent);

        // then
        verify(stringRedisTemplate, times(1)).unlink("recentlyView:member:%s:posts".formatted(MEMBER_BASIC_USER_UUID));
    }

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

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("발행된 게시글이 없는 회원 탈퇴 이벤트로 최근 본 게시글 제거를 건너뛰는 활동 수행")
    void testHandleRecentlyViewPostRemove_givenNoPublishedPosts_willSkipRemoval() {
        // when
        redisEventListener.handleRecentlyViewPostRemove(testMemberWithdrawEventWithoutPublishedPosts);

        // then
        verify(stringRedisTemplate, never()).execute(any(RedisCallback.class));
    }

    @Test
    @DisplayName("회원 탈퇴 이벤트로 게시글 조회수의 Redis 키 제거 활동 수행")
    void testHandlePostViewCountRemove_givenMemberWithdrawEvent_willRemoveRedisKeys() {
        // when
        redisEventListener.handlePostViewCountRemove(testMemberWithdrawEvent);

        // then
        verify(stringRedisTemplate, times(1)).unlink(
                Arrays.stream(TEST_POST_ULID_ARRAY).map("viewCount:comm_post:%s:view_count"::formatted).toList());
    }

    @Test
    @DisplayName("발행된 게시글이 없는 회원 탈퇴 이벤트로 게시글 조회수 제거를 건너뛰는 활동 수행")
    void testHandlePostViewCountRemove_givenNoPublishedPosts_willSkipRemoval() {
        // when
        redisEventListener.handlePostViewCountRemove(testMemberWithdrawEventWithoutPublishedPosts);

        // then
        verify(stringRedisTemplate, never()).unlink(anyCollection());
    }
}
