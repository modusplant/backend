package kr.modusplant.shared.framework.redis;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RedisUtils {
    public static final int KEY_BATCH_SIZE = 1000;
    private static final int ZSET_VALUE_BATCH_SIZE = 100; // ZREM 명령 하나가 Redis를 점유하는 시간을 제한하기 위한 값 묶음 크기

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

    public static void removeZSetValuesInBatch(StringRedisTemplate stringRedisTemplate, String keyPattern,
                                               Collection<String> values) {
        if (values.isEmpty()) {
            return;
        }
        RedisSerializer<String> serializer = stringRedisTemplate.getStringSerializer();
        byte[][] rawValues = values.stream().map(serializer::serialize).toArray(byte[][]::new);
        List<byte[][]> rawValueBatchLists = new ArrayList<>();
        for (int from = 0; from < rawValues.length; from += ZSET_VALUE_BATCH_SIZE) {
            rawValueBatchLists.add(
                    Arrays.copyOfRange(rawValues, from, Math.min(from + ZSET_VALUE_BATCH_SIZE, rawValues.length)));
        }

        consumeKeysInBatch(stringRedisTemplate, keyPattern, scanedKeyList ->
                stringRedisTemplate.executePipelined((RedisCallback<Object>) connection -> {
                    for (String key : scanedKeyList) {
                        byte[] rawKey = serializer.serialize(key);
                        for (byte[][] rawValueBatchList : rawValueBatchLists) {
                            connection.zSetCommands().zRem(rawKey, rawValueBatchList);
                        }
                    }
                    return null;
                }));
    }
}
