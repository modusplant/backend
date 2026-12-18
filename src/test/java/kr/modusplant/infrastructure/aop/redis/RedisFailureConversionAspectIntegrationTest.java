package kr.modusplant.infrastructure.aop.redis;

import kr.modusplant.shared.exception.ConnectionFailedException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static kr.modusplant.shared.exception.enums.GeneralErrorCode.CONNECTION_FAILED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class RedisFailureConversionAspectIntegrationTest {
    private final StringRedisTemplate stringRedisTemplate;
    private final RedisTemplate<String, Object> redisTemplate;

    @Autowired
    RedisFailureConversionAspectIntegrationTest(StringRedisTemplate stringRedisTemplate,
                                                RedisTemplate<String, Object> redisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.redisTemplate = redisTemplate;
    }

    @Test
    @DisplayName("템플릿 빈으로 자료형이 다른 키에 명령 실행 시 예외 반환")
    void testConvertFailureOfReturnedOperations_givenWrongTypeKey_willThrowException() {
        // given
        String key = "test:redis-failure-conversion:" + UUID.randomUUID();
        stringRedisTemplate.opsForValue().set(key, "value", Duration.ofSeconds(10));

        try {
            for (RedisOperations<String, ?> template : List.of(stringRedisTemplate, redisTemplate)) {
                // when
                ConnectionFailedException exception = assertThrows(ConnectionFailedException.class,
                        () -> template.opsForZSet().zCard(key));

                // then
                assertThat(exception.getErrorCode()).isEqualTo(CONNECTION_FAILED);
            }
        } finally {
            stringRedisTemplate.delete(key);
        }
    }
}
