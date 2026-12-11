package kr.modusplant.shared.library.redis;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RedisUtils {
    public static final int KEY_BATCH_SIZE = 1000;
    private static final int ZSET_VALUE_BATCH_SIZE = 1000;

    /**
     * Key(Prefix)와 Value를 결합하여 Redis Key 를 생성하는 메소드
     *
     * @param prefix - 예시) RESET_PASSWORD_PREFIX 값
     * @param dynamicValue - 예시) 특정 유저의 email
     * @return redisKey
     */
    public static String generateRedisKeyWithLowerCase(String prefix, String dynamicValue) {
        return prefix + dynamicValue.toLowerCase();
    }

    public static String generateRedisKeyWithEqualCase(String prefix, String dynamicValue) {
        return prefix + dynamicValue;
    }

    public static String generateRedisKeyWithEqualCase(String prefix, UUID dynamicValue) {
        return prefix + dynamicValue;
    }

    public static void consumeKeysInBatch(StringRedisTemplate stringRedisTemplate, String keyPattern,
                                          Consumer<List<String>> consumer) {
        ScanOptions scanOptions = ScanOptions.scanOptions().match(keyPattern).count(KEY_BATCH_SIZE).build();
        List<String> scanedKeyList = new ArrayList<>(KEY_BATCH_SIZE);
        try (Cursor<String> cursor = stringRedisTemplate.scan(scanOptions)) {
            while (cursor.hasNext()) {
                scanedKeyList.add(cursor.next());
                if (scanedKeyList.size() >= KEY_BATCH_SIZE) {
                    consumer.accept(scanedKeyList);
                    scanedKeyList = new ArrayList<>(KEY_BATCH_SIZE);
                }
            }
        }
        if (!scanedKeyList.isEmpty()) {
            consumer.accept(scanedKeyList);
        }
    }

    public static void biConsumeKeysInBatch(StringRedisTemplate stringRedisTemplate, String keyPattern,
                                            BiConsumer<String, String> biConsumer) {
        consumeKeysInBatch(stringRedisTemplate, keyPattern, scanedKeyList -> {
            List<String> values = stringRedisTemplate.opsForValue().multiGet(scanedKeyList);
            if (values == null) {
                return;
            }
            for (int i = 0; i < scanedKeyList.size(); i++) {
                String value = values.get(i);
                if (value != null) {
                    biConsumer.accept(scanedKeyList.get(i), value);
                }
            }
        });
    }

    public static long unlinkKeysInBatch(StringRedisTemplate stringRedisTemplate, String keyPattern) {
        AtomicLong unlinkedCount = new AtomicLong();
        consumeKeysInBatch(stringRedisTemplate, keyPattern, scanedKeyList -> {
            Long batchUnlinkedCount = stringRedisTemplate.unlink(scanedKeyList);
            unlinkedCount.addAndGet(batchUnlinkedCount);
        });
        return unlinkedCount.get();
    }

    public static void consumeZSetValuesInBatch(StringRedisTemplate stringRedisTemplate, String key,
                                                Consumer<List<String>> consumer) {
        ScanOptions scanOptions = ScanOptions.scanOptions().count(ZSET_VALUE_BATCH_SIZE).build();
        List<String> scanedValueList = new ArrayList<>(ZSET_VALUE_BATCH_SIZE);
        try (Cursor<ZSetOperations.TypedTuple<String>> cursor = stringRedisTemplate.opsForZSet().scan(key, scanOptions)) {
            while (cursor.hasNext()) {
                scanedValueList.add(cursor.next().getValue());
                if (scanedValueList.size() >= ZSET_VALUE_BATCH_SIZE) {
                    consumer.accept(scanedValueList);
                    scanedValueList.clear();
                }
            }
        }
        if (!scanedValueList.isEmpty()) {
            consumer.accept(scanedValueList);
        }
    }
}