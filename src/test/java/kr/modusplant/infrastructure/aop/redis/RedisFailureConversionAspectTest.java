package kr.modusplant.infrastructure.aop.redis;

import kr.modusplant.shared.exception.ConnectionFailedException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.Mockito;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.core.*;
import org.springframework.data.redis.core.script.RedisScript;

import java.util.List;

import static kr.modusplant.shared.exception.enums.GeneralErrorCode.CONNECTION_FAILED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@SuppressWarnings("unchecked")
class RedisFailureConversionAspectTest {
    private static final String KEY = "test:key";

    private final QueryTimeoutException redisFailure = new QueryTimeoutException("timeout");
    private final StringRedisTemplate stringRedisTemplate = Mockito.mock(StringRedisTemplate.class);
    private final ValueOperations<String, String> valueOperations = Mockito.mock(ValueOperations.class);
    private final ZSetOperations<String, String> zSetOperations = Mockito.mock(ZSetOperations.class);
    private final BoundValueOperations<String, String> boundValueOperations = Mockito.mock(BoundValueOperations.class);
    private final StringRedisTemplate advisedTemplate = createAdvisedTemplate();

    private StringRedisTemplate createAdvisedTemplate() {
        AspectJProxyFactory proxyFactory = new AspectJProxyFactory(stringRedisTemplate);
        proxyFactory.setProxyTargetClass(true);
        proxyFactory.addAspect(new RedisFailureConversionAspect());
        return proxyFactory.getProxy();
    }

    @Test
    @DisplayName("템플릿 직접 호출의 Redis 접근 실패 시 예외 반환")
    void testConvertFailure_givenTemplateFailure_willThrowException() {
        // given
        RedisScript<Long> script = RedisScript.of("return 1", Long.class);
        given(stringRedisTemplate.hasKey(KEY)).willThrow(redisFailure);
        given(stringRedisTemplate.delete(KEY)).willThrow(redisFailure);
        given(stringRedisTemplate.execute(script, List.of(KEY))).willThrow(redisFailure);
        given(stringRedisTemplate.executePipelined(any(RedisCallback.class))).willThrow(redisFailure);
        given(stringRedisTemplate.scan(ScanOptions.NONE)).willThrow(redisFailure);

        // when & then
        assertConnectionFailed(
                () -> advisedTemplate.hasKey(KEY),
                () -> advisedTemplate.delete(KEY),
                () -> advisedTemplate.execute(script, List.of(KEY)),
                () -> advisedTemplate.executePipelined((RedisCallback<Object>) connection -> null),
                () -> advisedTemplate.scan(ScanOptions.NONE));
    }

    @Test
    @DisplayName("연산 객체의 Redis 접근 실패 시 예외 반환")
    void testConvertFailureOfReturnedOperations_givenOperationsFailure_willThrowException() {
        // given
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(stringRedisTemplate.opsForZSet()).willReturn(zSetOperations);
        given(stringRedisTemplate.boundValueOps(KEY)).willReturn(boundValueOperations);
        given(valueOperations.get(KEY)).willThrow(redisFailure);
        given(zSetOperations.zCard(KEY)).willThrow(redisFailure);
        given(boundValueOperations.get()).willThrow(redisFailure);

        // when & then
        assertConnectionFailed(
                () -> advisedTemplate.opsForValue().get(KEY),
                () -> advisedTemplate.opsForZSet().zCard(KEY),
                () -> advisedTemplate.boundValueOps(KEY).get());
    }

    @Test
    @DisplayName("커서 순회 중 Redis 접근 실패 시 예외 반환")
    void testConvertFailure_givenCursorFailure_willThrowException() {
        // given
        Cursor<String> keyCursor = Mockito.mock(Cursor.class);
        Cursor<ZSetOperations.TypedTuple<String>> valueCursor = Mockito.mock(Cursor.class);
        given(stringRedisTemplate.scan(ScanOptions.NONE)).willReturn(keyCursor);
        given(stringRedisTemplate.opsForZSet()).willReturn(zSetOperations);
        given(zSetOperations.scan(KEY, ScanOptions.NONE)).willReturn(valueCursor);
        given(keyCursor.hasNext()).willThrow(redisFailure);
        given(valueCursor.hasNext()).willThrow(redisFailure);

        // when & then
        assertConnectionFailed(
                () -> advisedTemplate.scan(ScanOptions.NONE).hasNext(),
                () -> advisedTemplate.opsForZSet().scan(KEY, ScanOptions.NONE).hasNext());
    }

    @Test
    @DisplayName("데이터 접근 오류가 아닌 예외 발생 시 그대로 예외 반환")
    void testConvertFailure_givenOtherException_willThrowException() {
        // given
        IllegalArgumentException otherException = new IllegalArgumentException("other");
        given(stringRedisTemplate.hasKey(KEY)).willThrow(otherException);
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.get(KEY)).willThrow(otherException);

        // when & then
        assertThat(assertThrows(IllegalArgumentException.class, () -> advisedTemplate.hasKey(KEY)))
                .isSameAs(otherException);
        assertThat(assertThrows(IllegalArgumentException.class, () -> advisedTemplate.opsForValue().get(KEY)))
                .isSameAs(otherException);
    }

    @Test
    @DisplayName("Redis 접근 성공 시 연산 결과로 문자열 반환")
    void testConvertFailureOfReturnedOperations_givenSuccess_willReturnString() {
        // given
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.get(KEY)).willReturn("value");

        // when
        String result = advisedTemplate.opsForValue().get(KEY);

        // then
        assertThat(result).isEqualTo("value");
        verify(valueOperations).get(KEY);
    }

    private void assertConnectionFailed(Executable... executables) {
        for (Executable executable : executables) {
            ConnectionFailedException exception = assertThrows(ConnectionFailedException.class, executable);
            assertThat(exception.getErrorCode()).isEqualTo(CONNECTION_FAILED);
            assertThat(exception.getCause()).isSameAs(redisFailure);
        }
    }
}
