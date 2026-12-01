package kr.modusplant.domains.post.framework.outbound.redis;

import kr.modusplant.domains.post.common.util.domain.vo.PostIdTestUtils;
import kr.modusplant.shared.framework.jpa.generator.UlidIdGenerator;
import org.hibernate.generator.EventType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
class PostViewCountRedisRepositoryTest implements PostIdTestUtils {
    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private PostViewCountRedisRepository postViewCountRedisRepository;

    private static final String KEY_FORMAT = "viewCount:comm_post:%s:view_count";

    @Test
    @DisplayName("Redis에 값이 있으면 Long으로 변환하여 반환")
    void testRead_PostIdWithExistingRedisValue_willReturnLongValue() {
        // given
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.get(KEY_FORMAT.formatted(TEST_POST_ULID))).willReturn("20");

        // when
        Long result = postViewCountRedisRepository.read(testPostId);

        // then
        assertThat(result).isEqualTo(20L);
    }

    @Test
    @DisplayName("Redis에 값이 없으면 null 반환")
    void testRead_givenPostIdWithoutRedisValue_willReturnNull() {
        // given
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.get(KEY_FORMAT.formatted(TEST_POST_ULID))).willReturn(null);

        // when
        Long result = postViewCountRedisRepository.read(testPostId);

        // then
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("Redis에 조회수 키가 있으면 키 존재를 확인하는 스크립트로 증가시킨 Long 반환")
    void testIncreaseIfPresent_givenPostIdWithExistingRedisValue_willReturnLong() {
        // given
        @SuppressWarnings("unchecked")
        ArgumentCaptor<RedisScript<Long>> scriptCaptor = ArgumentCaptor.forClass(RedisScript.class);
        given(stringRedisTemplate.execute(scriptCaptor.capture(), eq(List.of(KEY_FORMAT.formatted(TEST_POST_ULID))))).willReturn(10L);

        // when
        Long result = postViewCountRedisRepository.increaseIfPresent(testPostId);

        // then
        assertThat(result).isEqualTo(10L);
        assertThat(scriptCaptor.getValue().getScriptAsString()).contains("EXISTS");
        then(stringRedisTemplate).should(never()).opsForValue();
    }

    @Test
    @DisplayName("Redis에 조회수 키가 없으면 null 반환")
    void testIncreaseIfPresent_givenPostIdWithoutRedisValue_willReturnNull() {
        // given
        given(stringRedisTemplate.execute(any(RedisScript.class), eq(List.of(KEY_FORMAT.formatted(TEST_POST_ULID))))).willReturn(null);

        // when
        Long result = postViewCountRedisRepository.increaseIfPresent(testPostId);

        // then
        assertThat(result).isNull();
    }

    @Test
    @DisplayName("기준 조회수를 키가 없을 때만 저장하는 스크립트로 증가시킨 Long 반환")
    void testIncreaseFromBase_givenPostIdAndBaseViewCount_willReturnLong() {
        // given
        @SuppressWarnings("unchecked")
        ArgumentCaptor<RedisScript<Long>> scriptCaptor = ArgumentCaptor.forClass(RedisScript.class);
        given(stringRedisTemplate.execute(scriptCaptor.capture(), eq(List.of(KEY_FORMAT.formatted(TEST_POST_ULID))), eq("20"))).willReturn(21L);

        // when
        Long result = postViewCountRedisRepository.increaseFromBase(testPostId, 20L);

        // then
        assertThat(result).isEqualTo(21L);
        assertThat(scriptCaptor.getValue().getScriptAsString()).contains("'NX'", "INCR");
    }

    @Test
    @DisplayName("Redis에 조회수 키가 없을 때만 조회수 값 저장")
    void testWriteIfAbsent_givenPostIdAndViewCount_willWriteIfAbsent() {
        // given
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);

        // when
        postViewCountRedisRepository.writeIfAbsent(testPostId,20L);

        // then
        then(valueOperations).should().setIfAbsent(KEY_FORMAT.formatted(TEST_POST_ULID),"20");
        then(valueOperations).should(never()).set(anyString(), anyString());
    }

    @Test
    @DisplayName("Redis에서 모든 값을 찾기")
    void testFindAll_givenNothing_willReturnViewCountMap() {
        // given
        UlidIdGenerator generator = new UlidIdGenerator();
        String ulid = generator.generate(null,null,null, EventType.INSERT);
        Set<String> keys = Set.of(
                KEY_FORMAT.formatted(TEST_POST_ULID),
                KEY_FORMAT.formatted(ulid)
        );
        given(stringRedisTemplate.keys("viewCount:comm_post:*:view_count")).willReturn(keys);
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.get(KEY_FORMAT.formatted(TEST_POST_ULID))).willReturn("10");
        given(valueOperations.get(KEY_FORMAT.formatted(ulid))).willReturn("20");

        // when
        Map<String, Long> result = postViewCountRedisRepository.findAll();

        // then
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.get(TEST_POST_ULID)).isEqualTo(10L);
        assertThat(result.get(ulid)).isEqualTo(20L);
    }

    @Test
    @DisplayName("조회 중 삭제되어 값이 없는 키를 제외한 Map 반환")
    void testFindAll_givenKeyDeletedDuringRead_willReturnMap() {
        // given
        UlidIdGenerator generator = new UlidIdGenerator();
        String ulid = generator.generate(null,null,null, EventType.INSERT);
        Set<String> keys = Set.of(
                KEY_FORMAT.formatted(TEST_POST_ULID),
                KEY_FORMAT.formatted(ulid)
        );
        given(stringRedisTemplate.keys("viewCount:comm_post:*:view_count")).willReturn(keys);
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.get(KEY_FORMAT.formatted(TEST_POST_ULID))).willReturn("10");
        given(valueOperations.get(KEY_FORMAT.formatted(ulid))).willReturn(null);

        // when
        Map<String, Long> result = postViewCountRedisRepository.findAll();

        // then
        assertThat(result.size()).isEqualTo(1);
        assertThat(result.get(TEST_POST_ULID)).isEqualTo(10L);
    }

}