package kr.modusplant.domains.post.framework.outbound.redis;

import kr.modusplant.domains.post.common.util.domain.vo.PostIdTestUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

class PostViewLockRedisRepositoryTest implements PostIdTestUtils {
    private final StringRedisTemplate stringRedisTemplate = Mockito.mock(StringRedisTemplate.class);

    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> valueOperations = Mockito.mock(ValueOperations.class);
    private final PostViewLockRedisRepository postViewLockRedisRepository =
            new PostViewLockRedisRepository(stringRedisTemplate);

    private static final String KEY_FORMAT = "viewCount:comm_post:%s:member:%s:lock";
    private static final String KEY_FORMAT_ANONYMOUS = "viewCount:comm_post:%s:guest:%s:lock";

    @Test
    @DisplayName("회원ID와 게시글ID가 주어졌을 때 Redis에 TTL 동안 락이 존재하면 조회수 증가 없이 true를 반환한다")
    void testLock_givenPostIdAndMemberUuidAndTtlWithExistingLock_willReturnTrue() {
        // given
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).willReturn(true);

        // when
        boolean result = postViewLockRedisRepository.lock(testPostId,MEMBER_BASIC_USER_UUID,10);

        // then
        assertThat(result).isEqualTo(true);
        then(stringRedisTemplate).should().opsForValue();
        then(valueOperations).should().setIfAbsent(String.format(KEY_FORMAT, TEST_POST_ULID, MEMBER_BASIC_USER_UUID),"",Duration.ofMinutes(10));
    }

    @Test
    @DisplayName("회원ID와 게시글ID가 주어졌을 때 Redis에 TTL 동안 락이 존재하지 않으면 false를 반환한다")
    void testLock_givenPostIdAndMemberUuidAndTtlWithoutExistingLock_willReturnFalse() {
        // given
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).willReturn(false);

        // when
        boolean result = postViewLockRedisRepository.lock(testPostId,MEMBER_BASIC_USER_UUID,10);

        // then
        assertThat(result).isEqualTo(false);
    }

    @Test
    @DisplayName("게스트ID와 게시글ID가 주어졌을 때 Redis에 TTL 동안 락이 존재하면 조회수 증가 없이 true를 반환한다")
    void testLockAnonymous_givenPostIdAndGuestIdAndTtlWithExistingLock_willReturnTrue() {
        // given
        UUID guestId = UUID.randomUUID();
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).willReturn(true);

        // when
        boolean result = postViewLockRedisRepository.lockAnonymous(testPostId,guestId,10);

        // then
        assertThat(result).isEqualTo(true);
        then(stringRedisTemplate).should().opsForValue();
        then(valueOperations).should().setIfAbsent(String.format(KEY_FORMAT_ANONYMOUS, TEST_POST_ULID, guestId),"",Duration.ofMinutes(10));
    }

    @Test
    @DisplayName("게스트ID와 게시글ID가 주어졌을 때 Redis에 TTL 동안 락이 존재하지 않으면 false를 반환한다")
    void testLockAnonymous_givenPostIdAndGuestIdAndTtlWithoutExistingLock_willReturnFalse() {
        // given
        UUID guestId = UUID.randomUUID();
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).willReturn(false);

        // when
        boolean result = postViewLockRedisRepository.lockAnonymous(testPostId,guestId,10);

        // then
        assertThat(result).isEqualTo(false);
    }

    @Test
    @DisplayName("게시글 식별자로 회원과 게스트의 모든 조회 락 제거 활동 수행")
    void testRemoveAllByPostId_givenPostId_willProcessAction() {
        // given
        List<String> keys = List.of(KEY_FORMAT.formatted(TEST_POST_ULID, MEMBER_BASIC_USER_UUID),
                KEY_FORMAT_ANONYMOUS.formatted(TEST_POST_ULID, UUID.randomUUID()));
        Iterator<String> iterator = keys.iterator();
        @SuppressWarnings("unchecked")
        Cursor<String> cursor = Mockito.mock(Cursor.class);
        given(cursor.hasNext()).willAnswer(invocation -> iterator.hasNext());
        given(cursor.next()).willAnswer(invocation -> iterator.next());
        given(stringRedisTemplate.scan(argThat(scanOptions -> scanOptions != null
                && "viewCount:comm_post:%s:*:lock".formatted(TEST_POST_ULID).equals(scanOptions.getPattern()))))
                .willReturn(cursor);
        List<String> removedKeys = new ArrayList<>();
        given(stringRedisTemplate.unlink(anyCollection())).willAnswer(invocation -> {
            Collection<String> batch = invocation.getArgument(0);
            removedKeys.addAll(batch);
            return (long) batch.size();
        });

        // when
        postViewLockRedisRepository.removeAllByPostId(testPostId);

        // then
        assertThat(removedKeys).isEqualTo(keys);
    }
}
