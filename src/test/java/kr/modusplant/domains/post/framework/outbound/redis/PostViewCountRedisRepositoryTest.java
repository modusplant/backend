package kr.modusplant.domains.post.framework.outbound.redis;

import kr.modusplant.domains.post.common.util.domain.vo.PostIdTestUtils;
import kr.modusplant.shared.framework.jpa.generator.UlidIdGenerator;
import org.hibernate.generator.EventType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatcher;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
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

    private static final String SCAN_PATTERN = "viewCount:comm_post:*:view_count";

    private static final int SCAN_BATCH_SIZE = 1000;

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
        List<String> keys = List.of(KEY_FORMAT.formatted(TEST_POST_ULID), KEY_FORMAT.formatted(ulid));
        Cursor<String> cursor = cursorOf(keys);
        given(stringRedisTemplate.scan(argThat(scanPattern(SCAN_PATTERN)))).willReturn(cursor);
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.multiGet(keys)).willReturn(List.of("10", "20"));

        // when
        Map<String, Long> result = postViewCountRedisRepository.findAll();

        // then
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.get(TEST_POST_ULID)).isEqualTo(10L);
        assertThat(result.get(ulid)).isEqualTo(20L);
        then(cursor).should().close();
        then(stringRedisTemplate).should(never()).keys(anyString());
    }

    @Test
    @DisplayName("스캔 배치 크기를 넘는 키를 배치 단위로 읽은 Map 반환")
    void testFindAll_givenKeysOverScanBatchSize_willReturnMap() {
        // given
        List<String> ulids = IntStream.range(0, SCAN_BATCH_SIZE + 1)
                .mapToObj(index -> new UlidIdGenerator().generate(null, null, null, EventType.INSERT))
                .toList();
        List<String> keys = ulids.stream().map(KEY_FORMAT::formatted).toList();
        Cursor<String> cursor = cursorOf(keys);
        given(stringRedisTemplate.scan(argThat(scanPattern(SCAN_PATTERN)))).willReturn(cursor);
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        List<Integer> batchSizes = new ArrayList<>();
        given(valueOperations.multiGet(anyCollection())).willAnswer(invocation -> {
            Collection<String> batch = invocation.getArgument(0);
            batchSizes.add(batch.size());
            return Collections.nCopies(batch.size(), "1");
        });

        // when
        Map<String, Long> result = postViewCountRedisRepository.findAll();

        // then
        assertThat(result.size()).isEqualTo(SCAN_BATCH_SIZE + 1);
        assertThat(batchSizes).isEqualTo(List.of(SCAN_BATCH_SIZE, 1));
    }

    @Test
    @DisplayName("조회 중 삭제되어 값이 없는 키를 제외한 Map 반환")
    void testFindAll_givenKeyDeletedDuringRead_willReturnMap() {
        // given
        UlidIdGenerator generator = new UlidIdGenerator();
        String ulid = generator.generate(null,null,null, EventType.INSERT);
        List<String> keys = List.of(KEY_FORMAT.formatted(TEST_POST_ULID), KEY_FORMAT.formatted(ulid));
        Cursor<String> cursor = cursorOf(keys);
        given(stringRedisTemplate.scan(argThat(scanPattern(SCAN_PATTERN)))).willReturn(cursor);
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.multiGet(keys)).willReturn(Arrays.asList("10", null));

        // when
        Map<String, Long> result = postViewCountRedisRepository.findAll();

        // then
        assertThat(result.size()).isEqualTo(1);
        assertThat(result.get(TEST_POST_ULID)).isEqualTo(10L);
    }

    @SuppressWarnings("unchecked")
    private Cursor<String> cursorOf(List<String> keys) {
        Iterator<String> iterator = keys.iterator();
        Cursor<String> cursor = Mockito.mock(Cursor.class);
        given(cursor.hasNext()).willAnswer(invocation -> iterator.hasNext());
        given(cursor.next()).willAnswer(invocation -> iterator.next());
        return cursor;
    }

    private ArgumentMatcher<ScanOptions> scanPattern(String pattern) {
        return scanOptions -> scanOptions != null && pattern.equals(scanOptions.getPattern());
    }
}