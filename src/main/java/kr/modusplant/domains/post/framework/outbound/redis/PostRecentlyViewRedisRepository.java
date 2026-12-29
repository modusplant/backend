package kr.modusplant.domains.post.framework.outbound.redis;

import kr.modusplant.domains.post.domain.vo.PostId;
import kr.modusplant.domains.post.usecase.port.repository.PostRecentlyViewRepository;
import kr.modusplant.shared.library.redis.RedisUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PostRecentlyViewRedisRepository implements PostRecentlyViewRepository {
    // recentlyView:member:{uuid}:posts - 회원이 본 게시글 ULID와 조회 시각(초)
    private static final String MEMBER_POSTS_KEY_FORMAT = "recentlyView:member:%s:posts";
    // recentlyView:post:{ulid}:viewers - 게시글을 본 회원 UUID와 조회 시각(초)
    private static final String POST_VIEWERS_KEY_FORMAT = "recentlyView:post:%s:viewers";
    // 조회 기록은 마지막 조회 후 7일까지만 유효
    private static final long RETENTION_SECONDS = Duration.ofDays(7).toSeconds();

    // 두 키에 같은 조회 쌍을 함께 기록하고, 보존 기간이 지난 원소 정리와 TTL 갱신을 한 스크립트에서 실행
    // KEYS[1]: 회원 키, KEYS[2]: 게시글 키, ARGV[1]: 게시글 ULID, ARGV[2]: 회원 UUID, ARGV[3]: 조회 시각, ARGV[4]: 보존 기간
    private static final RedisScript<Long> RECORD_VIEW_SCRIPT = new DefaultRedisScript<>(
            "local expireBefore = '(' .. (tonumber(ARGV[3]) - tonumber(ARGV[4])) "
                    + "redis.call('ZADD', KEYS[1], ARGV[3], ARGV[1]) "
                    + "redis.call('ZREMRANGEBYSCORE', KEYS[1], '-inf', expireBefore) "
                    + "redis.call('EXPIRE', KEYS[1], ARGV[4]) "
                    + "redis.call('ZADD', KEYS[2], ARGV[3], ARGV[2]) "
                    + "redis.call('ZREMRANGEBYSCORE', KEYS[2], '-inf', expireBefore) "
                    + "redis.call('EXPIRE', KEYS[2], ARGV[4]) "
                    + "return 1",
            Long.class
    );

    private final StringRedisTemplate stringRedisTemplate;

    public void recordViewPost(UUID memberUuid, PostId postId) {
        if (memberUuid == null) {
            return;
        }
        List<String> keys =
                List.of(generateMemberPostsKey(memberUuid.toString()), generatePostViewersKey(postId.getValue()));
        String currentSeconds = String.valueOf(getCurrentSeconds());
        stringRedisTemplate.execute(
                RECORD_VIEW_SCRIPT, keys,
                postId.getValue(), memberUuid.toString(), currentSeconds, String.valueOf(RETENTION_SECONDS));
    }

    public List<PostId> getRecentlyViewPostIds(UUID memberUuid, int page, int size) {
        long offset = (long) page * size;
        String memberPostsKey = generateMemberPostsKey(memberUuid.toString());
        double retentionStartSeconds = getRetentionStartSeconds();

        // 보존 기간 안의 기록만 최신 순으로 조회 (score 높은 것부터)
        Set<String> ulids = stringRedisTemplate.opsForZSet().reverseRangeByScore(
                memberPostsKey, retentionStartSeconds, Double.POSITIVE_INFINITY, offset, size);

        return ulids != null
                ? ulids.stream().map(PostId::create).toList()
                : List.of();
    }

    public long getTotalRecentlyViewPosts(UUID memberUuid) {
        String memberPostsKey = generateMemberPostsKey(memberUuid.toString());
        double retentionStartSeconds = getRetentionStartSeconds();
        Long totalCount = stringRedisTemplate.opsForZSet().count(
                memberPostsKey, retentionStartSeconds, Double.POSITIVE_INFINITY);
        return totalCount != null ? totalCount : 0;
    }

    public void removeViewPost(UUID memberUuid, PostId postId) {
        String memberPostsKey = generateMemberPostsKey(memberUuid.toString());
        stringRedisTemplate.opsForZSet().remove(memberPostsKey, postId.getValue());
    }

    public void removeMemberFromAllPostView(UUID memberUuid) {
        RedisSerializer<String> serializer = stringRedisTemplate.getStringSerializer();
        byte[] rawMemberUuid = serializer.serialize(memberUuid.toString());
        String memberPostsKey = generateMemberPostsKey(memberUuid.toString());
        RedisUtils.consumeZSetValuesInBatch(stringRedisTemplate, memberPostsKey, postUlidList ->
                stringRedisTemplate.executePipelined((RedisCallback<Object>) connection -> {
                    for (String postUlid : postUlidList) {
                        connection.zSetCommands().zRem(
                                serializer.serialize(generatePostViewersKey(postUlid)), rawMemberUuid);
                    }
                    return null;
                }));
        stringRedisTemplate.unlink(memberPostsKey);
    }

    public void removePostsFromAllPostView(List<PostId> postIds) {
        RedisSerializer<String> serializer = stringRedisTemplate.getStringSerializer();
        for (PostId postId : postIds) {
            byte[] rawPostUlid = serializer.serialize(postId.getValue());
            String postViewersKey = generatePostViewersKey(postId.getValue());
            RedisUtils.consumeZSetValuesInBatch(stringRedisTemplate, postViewersKey, viewerUuidList ->
                    stringRedisTemplate.executePipelined((RedisCallback<Object>) connection -> {
                        for (String viewerUuid : viewerUuidList) {
                            connection.zSetCommands().zRem(
                                    serializer.serialize(generateMemberPostsKey(viewerUuid)), rawPostUlid);
                        }
                        return null;
                    }));
            stringRedisTemplate.unlink(postViewersKey);
        }
    }

    private String generateMemberPostsKey(String memberUuid) {
        return MEMBER_POSTS_KEY_FORMAT.formatted(memberUuid);
    }

    private String generatePostViewersKey(String postUlid) {
        return POST_VIEWERS_KEY_FORMAT.formatted(postUlid);
    }

    private double getCurrentSeconds() {
        return System.currentTimeMillis() / 1000.0;
    }

    private double getRetentionStartSeconds() {
        return getCurrentSeconds() - RETENTION_SECONDS;
    }
}
