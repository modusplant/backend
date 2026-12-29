package kr.modusplant.domains.post.framework.outbound.redis;

import kr.modusplant.domains.post.domain.vo.PostId;
import kr.modusplant.domains.post.usecase.port.repository.PostViewCountRepository;
import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import kr.modusplant.shared.library.redis.RedisUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class PostViewCountRedisRepository implements PostViewCountRepository {
    // viewCount:comm_post:{ulid}:view_count
    private static final String KEY_FORMAT = "viewCount:comm_post:%s:view_count";

    // 키가 없으면 INCR가 키를 1로 생성하므로, 키가 있을 때만 증가시키고 없으면 nil 반환
    private static final RedisScript<Long> INCREASE_IF_PRESENT_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('EXISTS', KEYS[1]) == 1 then return redis.call('INCR', KEYS[1]) end return false",
            Long.class
    );

    // 키 생성과 증가 사이에 키가 변경되지 않도록 한 스크립트에서 실행
    private static final RedisScript<Long> INCREASE_FROM_BASE_SCRIPT = new DefaultRedisScript<>(
            "redis.call('SET', KEYS[1], ARGV[1], 'NX') return redis.call('INCR', KEYS[1])",
            Long.class
    );

    private final StringRedisTemplate stringRedisTemplate;

    @SuppressWarnings({"UnreachableCode"})
    public Long read(PostId postId) {
        String key = generatedKey(postId.getValue());
        String result = stringRedisTemplate.opsForValue().get(key);
        return result == null ? null : Long.parseLong(result);
    }

    public Long increaseIfPresent(PostId postId) {
        String key = generatedKey(postId.getValue());
        return stringRedisTemplate.execute(INCREASE_IF_PRESENT_SCRIPT, List.of(key));
    }

    public Long increaseFromBase(PostId postId, Long baseViewCount) {
        String key = generatedKey(postId.getValue());
        return stringRedisTemplate.execute(INCREASE_FROM_BASE_SCRIPT, List.of(key), String.valueOf(baseViewCount));
    }

    public void writeIfAbsent(PostId postId, Long viewCount) {
        String key = generatedKey(postId.getValue());
        stringRedisTemplate.opsForValue().setIfAbsent(key, String.valueOf(viewCount));
    }

    public Map<PostId, Long> findAll() {
        Map<PostId, Long> result = new HashMap<>();
        RedisUtils.biConsumeKeysInBatch(stringRedisTemplate, KEY_FORMAT.formatted("*"),
                (key, count) -> result.put(PostId.create(extractUlidFromKey(key)), Long.valueOf(count)));
        return result;
    }

    public void remove(PostId postId) {
        stringRedisTemplate.unlink(generatedKey(postId.getValue()));
    }

    private String generatedKey(String ulid) {
        return KEY_FORMAT.formatted(ulid);
    }

    private String extractUlidFromKey(String key) {
        String[] parts = key.split(":");
        if (parts.length == 4) {
            return parts[2];
        }
        throw new InvalidValueException(GeneralErrorCode.MALFORMED_INPUT, "redisKey");
    }
}
