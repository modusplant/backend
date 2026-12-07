package kr.modusplant.domains.post.framework.outbound.redis;

import kr.modusplant.domains.post.domain.vo.PostId;
import kr.modusplant.domains.post.usecase.port.repository.PostViewCountRepository;
import kr.modusplant.shared.exception.InvalidValueException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class PostViewCountRedisRepository implements PostViewCountRepository {
    // viewCount:comm_post:{ulid}:view_count
    private static final String KEY_FORMAT = "viewCount:comm_post:%s:view_count";

    private static final int SCAN_BATCH_SIZE = 1000;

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
        String result = stringRedisTemplate.opsForValue().get(generatedKey(postId.getValue()));
        return result == null ? null : Long.parseLong(result);
    }

    public Long increaseIfPresent(PostId postId) {
        return stringRedisTemplate.execute(INCREASE_IF_PRESENT_SCRIPT, List.of(generatedKey(postId.getValue())));
    }

    public Long increaseFromBase(PostId postId, Long baseViewCount) {
        return stringRedisTemplate.execute(INCREASE_FROM_BASE_SCRIPT, List.of(generatedKey(postId.getValue())), String.valueOf(baseViewCount));
    }

    public void writeIfAbsent(PostId postId, Long viewCount) {
        stringRedisTemplate.opsForValue().setIfAbsent(generatedKey(postId.getValue()), String.valueOf(viewCount));
    }

    public Map<String, Long> findAll() {
        ScanOptions scanOptions = ScanOptions.scanOptions().match(KEY_FORMAT.formatted("*")).count(SCAN_BATCH_SIZE).build();
        Map<String, Long> result = new HashMap<>();
        List<String> keys = new ArrayList<>(SCAN_BATCH_SIZE);
        try (Cursor<String> cursor = stringRedisTemplate.scan(scanOptions)) {
            while (cursor.hasNext()) {
                keys.add(cursor.next());
                if (keys.size() >= SCAN_BATCH_SIZE) {
                    putViewCounts(keys, result);
                }
            }
        }
        putViewCounts(keys, result);
        return result;
    }

    private void putViewCounts(List<String> keys, Map<String, Long> result) {
        if (keys.isEmpty()) {
            return;
        }
        List<String> counts = stringRedisTemplate.opsForValue().multiGet(keys);
        if (counts == null) {
            return;
        }
        for (int i = 0; i < keys.size(); i++) {
            String count = counts.get(i);
            if (count == null) {
                continue;
            }
            result.put(extractUlidFromKey(keys.get(i)), Long.valueOf(count));
        }
        keys.clear();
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
