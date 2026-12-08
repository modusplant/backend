package kr.modusplant.domains.post.framework.outbound.redis;

import kr.modusplant.domains.post.common.util.domain.vo.PostIdTestUtils;
import kr.modusplant.domains.post.domain.vo.PostId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisZSetCommands;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class PostRecentlyViewRedisRepositoryTest implements PostIdTestUtils {
    private final StringRedisTemplate stringRedisTemplate = Mockito.mock(StringRedisTemplate.class);
    @SuppressWarnings("unchecked")
    private final ZSetOperations<String, String> zSetOperations = Mockito.mock(ZSetOperations.class);
    private final PostRecentlyViewRedisRepository postRecentlyViewRedisRepository =
            new PostRecentlyViewRedisRepository(stringRedisTemplate);

    private static final String MEMBER_POSTS_KEY_FORMAT = "recentlyView:member:%s:posts";
    private static final String POST_VIEWERS_KEY_FORMAT = "recentlyView:post:%s:viewers";
    private static final String RETENTION_SECONDS = "604800";

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("유효한 파라미터로 조회 기록 저장 활동 수행")
    void testRecordViewPost_givenValidParameters_willRecordViewPost() {
        // given
        List<String> keys = List.of(MEMBER_POSTS_KEY_FORMAT.formatted(MEMBER_BASIC_USER_UUID),
                POST_VIEWERS_KEY_FORMAT.formatted(testPostId.getValue()));

        // when
        postRecentlyViewRedisRepository.recordViewPost(MEMBER_BASIC_USER_UUID, testPostId);

        // then
        verify(stringRedisTemplate).execute(any(RedisScript.class), eq(keys), eq(testPostId.getValue()),
                eq(MEMBER_BASIC_USER_UUID.toString()), anyString(), eq(RETENTION_SECONDS));
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("회원 식별자가 null일 때 조회 기록 저장 생략 활동 수행")
    void testRecordViewPost_givenNullMemberId_willSkipRecord() {
        // given & when
        postRecentlyViewRedisRepository.recordViewPost(null, testPostId);

        // then
        verify(stringRedisTemplate, never()).execute(any(RedisScript.class), any(List.class), any(Object[].class));
    }

    @Test
    @DisplayName("저장된 조회 기록이 있을 때 List 반환")
    void testGetRecentlyViewPostIds_givenStoredRecords_willReturnList() {
        // given
        String key = MEMBER_POSTS_KEY_FORMAT.formatted(MEMBER_BASIC_USER_UUID);
        int page = 1;
        int size = 2;
        Set<String> ulids = new LinkedHashSet<>();
        ulids.add(testPostId.getValue());
        ulids.add(testPostId2.getValue());
        given(stringRedisTemplate.opsForZSet()).willReturn(zSetOperations);
        given(zSetOperations.reverseRangeByScore(eq(key), anyDouble(), eq(Double.POSITIVE_INFINITY), eq(2L), eq(2L)))
                .willReturn(ulids);

        // when
        List<PostId> results = postRecentlyViewRedisRepository.getRecentlyViewPostIds(MEMBER_BASIC_USER_UUID, page, size);

        // then
        assertThat(results).containsExactly(testPostId, testPostId2);
    }

    @Test
    @DisplayName("저장된 조회 기록이 없을 때 빈 List 반환")
    void testGetRecentlyViewPostIds_givenNoStoredRecords_willReturnEmptyList() {
        // given
        String key = MEMBER_POSTS_KEY_FORMAT.formatted(MEMBER_BASIC_USER_UUID);
        given(stringRedisTemplate.opsForZSet()).willReturn(zSetOperations);
        given(zSetOperations.reverseRangeByScore(eq(key), anyDouble(), eq(Double.POSITIVE_INFINITY), eq(0L), eq(5L)))
                .willReturn(null);

        // when
        List<PostId> results = postRecentlyViewRedisRepository.getRecentlyViewPostIds(MEMBER_BASIC_USER_UUID, 0, 5);

        // then
        assertThat(results).isEmpty();
    }

    @Test
    @DisplayName("회원 식별자로 long 반환")
    void testGetTotalRecentlyViewPosts_givenMemberId_willReturnLong() {
        // given
        String key = MEMBER_POSTS_KEY_FORMAT.formatted(MEMBER_BASIC_USER_UUID);
        given(stringRedisTemplate.opsForZSet()).willReturn(zSetOperations);
        given(zSetOperations.count(eq(key), anyDouble(), eq(Double.POSITIVE_INFINITY))).willReturn(15L);

        // when
        long totalCount = postRecentlyViewRedisRepository.getTotalRecentlyViewPosts(MEMBER_BASIC_USER_UUID);

        // then
        assertThat(totalCount).isEqualTo(15L);
    }

    @Test
    @DisplayName("집계 결과가 null일 때 0 long 반환")
    void testGetTotalRecentlyViewPosts_givenNullCount_willReturnLong() {
        // given
        String key = MEMBER_POSTS_KEY_FORMAT.formatted(MEMBER_BASIC_USER_UUID);
        given(stringRedisTemplate.opsForZSet()).willReturn(zSetOperations);
        given(zSetOperations.count(eq(key), anyDouble(), eq(Double.POSITIVE_INFINITY))).willReturn(null);

        // when
        long totalCount = postRecentlyViewRedisRepository.getTotalRecentlyViewPosts(MEMBER_BASIC_USER_UUID);

        // then
        assertThat(totalCount).isZero();
    }

    @Test
    @DisplayName("회원 식별자와 게시글 식별자로 최근 본 게시글 삭제 활동 수행")
    void testRemoveViewPost_givenMemberIdAndPostId_willRemoveViewPost() {
        // given
        String key = MEMBER_POSTS_KEY_FORMAT.formatted(MEMBER_BASIC_USER_UUID);
        given(stringRedisTemplate.opsForZSet()).willReturn(zSetOperations);

        // when
        postRecentlyViewRedisRepository.removeViewPost(MEMBER_BASIC_USER_UUID, testPostId);

        // then
        verify(zSetOperations).remove(key, testPostId.getValue());
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("회원 식별자로 모든 게시글의 조회자 기록에서 회원 삭제 활동 수행")
    void testRemoveMemberFromAllPostView_givenMemberId_willRemoveMemberFromAllPostView() {
        // given
        String memberPostsKey = MEMBER_POSTS_KEY_FORMAT.formatted(MEMBER_BASIC_USER_UUID);
        ZSetOperations.TypedTuple<String> tuple = Mockito.mock(ZSetOperations.TypedTuple.class);
        given(tuple.getValue()).willReturn(testPostId.getValue());
        Cursor<ZSetOperations.TypedTuple<String>> cursor = Mockito.mock(Cursor.class);
        given(cursor.hasNext()).willReturn(true, false);
        given(cursor.next()).willReturn(tuple);
        given(stringRedisTemplate.opsForZSet()).willReturn(zSetOperations);
        given(zSetOperations.scan(eq(memberPostsKey), any(ScanOptions.class))).willReturn(cursor);
        given(stringRedisTemplate.getStringSerializer()).willReturn(StringRedisSerializer.UTF_8);

        // when
        postRecentlyViewRedisRepository.removeMemberFromAllPostView(MEMBER_BASIC_USER_UUID);

        // then
        ArgumentCaptor<RedisCallback<Object>> callbackCaptor = ArgumentCaptor.forClass(RedisCallback.class);
        verify(stringRedisTemplate).executePipelined(callbackCaptor.capture());
        RedisConnection connection = Mockito.mock(RedisConnection.class);
        RedisZSetCommands zSetCommands = Mockito.mock(RedisZSetCommands.class);
        given(connection.zSetCommands()).willReturn(zSetCommands);
        callbackCaptor.getValue().doInRedis(connection);
        verify(zSetCommands).zRem(
                eq(POST_VIEWERS_KEY_FORMAT.formatted(testPostId.getValue()).getBytes(StandardCharsets.UTF_8)),
                eq(MEMBER_BASIC_USER_UUID.toString().getBytes(StandardCharsets.UTF_8)));
        verify(stringRedisTemplate).unlink(memberPostsKey);
    }

    @SuppressWarnings("unchecked")
    @Test
    @DisplayName("게시글 식별자 목록으로 모든 조회자의 최근 본 게시글에서 게시글 삭제 활동 수행")
    void testRemovePostsFromAllViewers_givenPostIds_willRemovePostsFromAllViewers() {
        // given
        String postViewersKey = POST_VIEWERS_KEY_FORMAT.formatted(testPostId.getValue());
        ZSetOperations.TypedTuple<String> tuple = Mockito.mock(ZSetOperations.TypedTuple.class);
        given(tuple.getValue()).willReturn(MEMBER_BASIC_USER_UUID.toString());
        Cursor<ZSetOperations.TypedTuple<String>> cursor = Mockito.mock(Cursor.class);
        given(cursor.hasNext()).willReturn(true, false);
        given(cursor.next()).willReturn(tuple);
        given(stringRedisTemplate.opsForZSet()).willReturn(zSetOperations);
        given(zSetOperations.scan(eq(postViewersKey), any(ScanOptions.class))).willReturn(cursor);
        given(stringRedisTemplate.getStringSerializer()).willReturn(StringRedisSerializer.UTF_8);

        // when
        postRecentlyViewRedisRepository.removePostsFromAllViewers(List.of(testPostId));

        // then
        ArgumentCaptor<RedisCallback<Object>> callbackCaptor = ArgumentCaptor.forClass(RedisCallback.class);
        verify(stringRedisTemplate).executePipelined(callbackCaptor.capture());
        RedisConnection connection = Mockito.mock(RedisConnection.class);
        RedisZSetCommands zSetCommands = Mockito.mock(RedisZSetCommands.class);
        given(connection.zSetCommands()).willReturn(zSetCommands);
        callbackCaptor.getValue().doInRedis(connection);
        verify(zSetCommands).zRem(
                eq(MEMBER_POSTS_KEY_FORMAT.formatted(MEMBER_BASIC_USER_UUID).getBytes(StandardCharsets.UTF_8)),
                eq(testPostId.getValue().getBytes(StandardCharsets.UTF_8)));
        verify(stringRedisTemplate).unlink(postViewersKey);
    }
}
