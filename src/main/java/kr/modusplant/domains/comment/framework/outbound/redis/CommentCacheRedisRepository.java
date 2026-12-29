package kr.modusplant.domains.comment.framework.outbound.redis;

import kr.modusplant.domains.comment.domain.vo.CommentAuthorId;
import kr.modusplant.domains.comment.domain.vo.CommentPath;
import kr.modusplant.domains.comment.domain.vo.ParentPostId;
import kr.modusplant.domains.comment.usecase.port.repository.CommentCacheRepository;
import kr.modusplant.shared.exception.ConnectionFailedException;
import kr.modusplant.shared.library.redis.RedisUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.IntSupplier;

import static kr.modusplant.shared.exception.enums.GeneralErrorCode.CONNECTION_FAILED;

@Repository
@RequiredArgsConstructor
public class CommentCacheRedisRepository implements CommentCacheRepository {
    private final StringRedisTemplate stringRedisTemplate;

    // comment:idempotency:post:{ulid}:comment-path:{path}:member-uuid:{uuid} - 작성자별 멱등성 마커(값은 빈 문자열)
    private static final String IDEMPOTENCY_KEY_FORMAT =
            "comment:idempotency:post:%s:comment-path:%s:member-uuid:%s";
    // comment:sibling-order:post:{ulid}:parent:{parentPath|ROOT} - 같은 부모 아래 마지막으로 발급된 형제 순서 카운터에 대한 키
    private static final String SIBLING_ORDER_KEY_FORMAT = "comment:sibling-order:post:%s:parent:%s";
    // parentPath가 빈 문자열(루트)일 때 카운터 키에 넣을 리터럴 식별자 (빈 식별자 방지)
    private static final String ROOT_PARENT_IDENTIFIER = "ROOT";
    // 댓글 경로가 포함된 모든 캐시 키의 스캔 패턴 목록
    private static final List<String> ALL_PATH_CACHE_KEY_PATTERNS =
            List.of("comment:idempotency:*", "comment:sibling-order:*");

    private static final Duration IDEMPOTENCY_TTL = Duration.ofSeconds(5);
    private static final Duration SIBLING_ORDER_TTL = Duration.ofHours(1);

    @Override
    public Optional<CommentPath> reservePathWithIdempotencyMarker(ParentPostId parentPostId,
                                                                  CommentPath requestedPath,
                                                                  CommentAuthorId commentAuthorId,
                                                                  IntSupplier getMaximumSiblingPathOrderFromDB) {
        String postIdValue = parentPostId.getValue();
        String pathValue = requestedPath.getValue();
        String idempotencyKey = getIdempotencyKey(parentPostId, requestedPath, commentAuthorId);

        Boolean reserveSucceeded = stringRedisTemplate.opsForValue().setIfAbsent(idempotencyKey, "", IDEMPOTENCY_TTL);
        if (reserveSucceeded == null) {
            throw new ConnectionFailedException(CONNECTION_FAILED, "redis");
        }
        if (reserveSucceeded.equals(Boolean.FALSE)) {
            return Optional.empty();
        }

        String parentPath = getParentPath(pathValue);
        long nextPathOrder = issueNextSiblingPathOrder(postIdValue, parentPath, getMaximumSiblingPathOrderFromDB);
        String reservedPath = parentPath.isEmpty()
                ? String.valueOf(nextPathOrder)
                : parentPath + "." + nextPathOrder;

        return Optional.of(CommentPath.create(reservedPath));
    }

    @Override
    public void removeIdempotencyMarker(ParentPostId parentPostId, CommentPath requestedPath, CommentAuthorId commentAuthorId) {
        String idempotencyKey = getIdempotencyKey(parentPostId, requestedPath, commentAuthorId);
        try {
            stringRedisTemplate.delete(idempotencyKey);
        } catch (ConnectionFailedException e) {
            stringRedisTemplate.opsForValue().set(idempotencyKey, "", IDEMPOTENCY_TTL);
            throw e;
        }
    }

    @Override
    public void removeAllByPostId(ParentPostId parentPostId) {
        String postIdValue = parentPostId.getValue();
        removeAllByKeyPatterns(List.of(
                IDEMPOTENCY_KEY_FORMAT.formatted(postIdValue, "*", "*"),
                SIBLING_ORDER_KEY_FORMAT.formatted(postIdValue, "*")));
    }

    @Override
    public long removeAll() {
        return removeAllByKeyPatterns(ALL_PATH_CACHE_KEY_PATTERNS);
    }

    private String getParentPath(String path) {
        int lastDotIndex = path.lastIndexOf('.');
        return lastDotIndex < 0 ? "" : path.substring(0, lastDotIndex);
    }

    private long issueNextSiblingPathOrder(String postIdValue, String parentPath,
                                           IntSupplier getMaximumSiblingPathOrderFromDB) {
        String counterKey = SIBLING_ORDER_KEY_FORMAT.formatted(
                postIdValue, parentPath.isEmpty() ? ROOT_PARENT_IDENTIFIER : parentPath);

        if (!stringRedisTemplate.hasKey(counterKey)) {
            int maximumSiblingPathOrder = getMaximumSiblingPathOrderFromDB.getAsInt();
            stringRedisTemplate.opsForValue()
                    .setIfAbsent(counterKey, String.valueOf(maximumSiblingPathOrder), SIBLING_ORDER_TTL);
        }

        Long nextPathOrder = stringRedisTemplate.opsForValue().increment(counterKey);
        if (nextPathOrder == null) {
            throw new ConnectionFailedException(CONNECTION_FAILED, "redis");
        }
        stringRedisTemplate.expire(counterKey, SIBLING_ORDER_TTL);

        return nextPathOrder;
    }

    private String getIdempotencyKey(ParentPostId parentPostId, CommentPath requestedPath, CommentAuthorId commentAuthorId) {
        return IDEMPOTENCY_KEY_FORMAT.formatted(
                parentPostId.getValue(), requestedPath.getValue(), commentAuthorId.getValue());
    }

    private long removeAllByKeyPatterns(List<String> keyPatterns) {
        long removedCount = 0;
        for (String keyPattern : keyPatterns) {
            removedCount += RedisUtils.unlinkKeysInBatch(stringRedisTemplate, keyPattern);
        }
        return removedCount;
    }
}
