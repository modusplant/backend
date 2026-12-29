package kr.modusplant.domains.comment.framework.outbound.redis;

import kr.modusplant.domains.comment.common.util.domain.vo.CommentAuthorIdTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.CommentPathTestUtils;
import kr.modusplant.domains.comment.common.util.domain.vo.ParentPostIdTestUtils;
import kr.modusplant.domains.comment.domain.vo.CommentPath;
import kr.modusplant.shared.exception.ConnectionFailedException;
import kr.modusplant.shared.exception.enums.GeneralErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatcher;
import org.mockito.Mockito;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.*;
import java.util.function.IntSupplier;
import java.util.stream.IntStream;

import static kr.modusplant.domains.member.common.constant.MemberConstant.MEMBER_BASIC_USER_UUID;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

public class CommentCacheRedisRepositoryTest implements ParentPostIdTestUtils, CommentPathTestUtils, CommentAuthorIdTestUtils {
    private final StringRedisTemplate stringRedisTemplate = Mockito.mock(StringRedisTemplate.class);

    @SuppressWarnings("unchecked")
    private final ValueOperations<String, String> valueOperations = Mockito.mock(ValueOperations.class);

    private final CommentCacheRedisRepository repository = new CommentCacheRedisRepository(stringRedisTemplate);

    private static final Duration IDEMPOTENCY_TTL = Duration.ofSeconds(5);
    private static final Duration SIBLING_ORDER_TTL = Duration.ofHours(1);
    private static final String IDEMPOTENCY_SCAN_PATTERN = "comment:idempotency:*";
    private static final String SIBLING_ORDER_SCAN_PATTERN = "comment:sibling-order:*";
    private static final int SCAN_BATCH_SIZE = 1000;
    private static final IntSupplier FAILING_DATABASE_LOOKUP = () -> {
        throw new AssertionError("database lower-bound lookup must not run when the counter is warm");
    };

    private String idempotencyKey(String pathValue) {
        return "comment:idempotency:post:" + TEST_POST_ULID + ":comment-path:" + pathValue
                + ":member-uuid:" + MEMBER_BASIC_USER_UUID;
    }

    private String counterKey(String parentIdentifier) {
        return "comment:sibling-order:post:" + TEST_POST_ULID + ":parent:" + parentIdentifier;
    }

    @Test
    @DisplayName("차가운 카운터로 새 요청 예약 시 DB 하한값에서 발급된 CommentPath 반환")
    void testReservePathWithIdempotencyMarker_givenNewRequestWithColdCounter_willReturnCommentPath() {
        // given
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).willReturn(true);
        given(stringRedisTemplate.hasKey(counterKey("ROOT"))).willReturn(false);
        given(valueOperations.increment(counterKey("ROOT"))).willReturn(5L);

        // when
        Optional<CommentPath> result = repository.reservePathWithIdempotencyMarker(
                testParentPostId, testCommentRootPath, testCommentAuthorId, () -> 4);

        // then
        assertThat(result).contains(CommentPath.create("5"));
        then(valueOperations).should(times(1)).setIfAbsent(idempotencyKey("1"), "", IDEMPOTENCY_TTL);
        then(valueOperations).should(times(1)).setIfAbsent(counterKey("ROOT"), "4", SIBLING_ORDER_TTL);
        then(valueOperations).should(times(1)).increment(counterKey("ROOT"));
        then(stringRedisTemplate).should(times(1)).expire(counterKey("ROOT"), SIBLING_ORDER_TTL);
    }

    @Test
    @DisplayName("이미 처리된 요청이면 멱등성 마커의 만료 시간을 갱신하지 않고 빈 Optional 반환")
    void testReservePathWithIdempotencyMarker_givenDuplicateRequest_willReturnEmptyOptional() {
        // given
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.setIfAbsent(eq(idempotencyKey("1")), eq(""), eq(IDEMPOTENCY_TTL))).willReturn(false);

        // when
        Optional<CommentPath> result = repository.reservePathWithIdempotencyMarker(
                testParentPostId, testCommentRootPath, testCommentAuthorId, FAILING_DATABASE_LOOKUP);

        // then
        assertThat(result).isEmpty();
        then(stringRedisTemplate).should(never()).expire(anyString(), any(Duration.class));
        then(stringRedisTemplate).should(never()).hasKey(anyString());
        then(valueOperations).should(never()).increment(anyString());
    }

    @Test
    @DisplayName("살아 있는 카운터로 예약 시 DB 조회 없이 CommentPath 반환")
    void testReservePathWithIdempotencyMarker_givenWarmSiblingCounter_willReturnCommentPath() {
        // given
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).willReturn(true);
        given(stringRedisTemplate.hasKey(counterKey("ROOT"))).willReturn(true);
        given(valueOperations.increment(counterKey("ROOT"))).willReturn(3L);

        // when
        Optional<CommentPath> result = repository.reservePathWithIdempotencyMarker(
                testParentPostId, testCommentRootPath, testCommentAuthorId, FAILING_DATABASE_LOOKUP);

        // then
        assertThat(result).contains(CommentPath.create("3"));
        then(valueOperations).should(never()).setIfAbsent(eq(counterKey("ROOT")), anyString(), any(Duration.class));
        then(stringRedisTemplate).should(times(1)).expire(counterKey("ROOT"), SIBLING_ORDER_TTL);
    }

    @Test
    @DisplayName("중첩 경로 예약 시 부모 경로가 접두어로 붙은 CommentPath 반환")
    void testReservePathWithIdempotencyMarker_givenNestedPath_willReturnParentPrefixedCommentPath() {
        // given
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).willReturn(true);
        given(stringRedisTemplate.hasKey(counterKey("1"))).willReturn(false);
        given(valueOperations.increment(counterKey("1"))).willReturn(4L);

        // when
        Optional<CommentPath> result = repository.reservePathWithIdempotencyMarker(
                testParentPostId, testCommentPath, testCommentAuthorId, () -> 3);

        // then
        assertThat(result).contains(CommentPath.create("1.4"));
        then(valueOperations).should(times(1)).setIfAbsent(idempotencyKey("1.2"), "", IDEMPOTENCY_TTL);
        then(valueOperations).should(times(1)).setIfAbsent(counterKey("1"), "3", SIBLING_ORDER_TTL);
    }

    @Test
    @DisplayName("Redis가 null을 응답하면 예외 반환")
    void testReservePathWithIdempotencyMarker_givenNullReplyFromRedis_willThrowException() {
        // given
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).willReturn(null);

        // when
        ConnectionFailedException ex = assertThrows(ConnectionFailedException.class,
                () -> repository.reservePathWithIdempotencyMarker(testParentPostId, testCommentRootPath, testCommentAuthorId, () -> 0));

        // then
        assertThat(ex.getErrorCode()).isEqualTo(GeneralErrorCode.CONNECTION_FAILED);
    }

    @Test
    @DisplayName("DB 하한값 조회 중 데이터 접근 오류 발생 시 Redis 연결 실패로 변환하지 않고 그대로 예외 반환")
    void testReservePathWithIdempotencyMarker_givenDatabaseFailure_willThrowException() {
        // given
        QueryTimeoutException databaseFailure = new QueryTimeoutException("database down");
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        given(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class))).willReturn(true);
        given(stringRedisTemplate.hasKey(counterKey("ROOT"))).willReturn(false);

        // when
        QueryTimeoutException ex = assertThrows(QueryTimeoutException.class,
                () -> repository.reservePathWithIdempotencyMarker(testParentPostId, testCommentRootPath, testCommentAuthorId, () -> {
                    throw databaseFailure;
                }));

        // then
        assertThat(ex).isSameAs(databaseFailure);
    }

    @Test
    @DisplayName("요청 경로로 멱등성 마커 제거 활동 수행")
    void testRemoveIdempotencyMarker_givenRequestedPath_willProcessAction() {
        // when
        repository.removeIdempotencyMarker(testParentPostId, testCommentPath, testCommentAuthorId);

        // then
        then(stringRedisTemplate).should(times(1)).delete(idempotencyKey("1.2"));
        then(stringRedisTemplate).should(never()).opsForValue();
    }

    @Test
    @DisplayName("멱등성 마커 제거 실패 시 마커를 다시 저장하고 예외 반환")
    void testRemoveIdempotencyMarker_givenRemovalFailure_willThrowException() {
        // given
        ConnectionFailedException removalFailure =
                new ConnectionFailedException(GeneralErrorCode.CONNECTION_FAILED, "redis");
        given(stringRedisTemplate.delete(idempotencyKey("1.2"))).willThrow(removalFailure);
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);

        // when
        ConnectionFailedException ex = assertThrows(ConnectionFailedException.class,
                () -> repository.removeIdempotencyMarker(testParentPostId, testCommentPath, testCommentAuthorId));

        // then
        assertThat(ex).isSameAs(removalFailure);
        assertThat(ex.getErrorCode()).isEqualTo(GeneralErrorCode.CONNECTION_FAILED);
        then(valueOperations).should(times(1)).set(idempotencyKey("1.2"), "", IDEMPOTENCY_TTL);
    }

    @Test
    @DisplayName("멱등성 마커 제거와 재저장 모두 실패 시 예외 반환")
    void testRemoveIdempotencyMarker_givenRemovalAndStoringFailure_willThrowException() {
        // given
        ConnectionFailedException storingFailure =
                new ConnectionFailedException(GeneralErrorCode.CONNECTION_FAILED, "redis");
        given(stringRedisTemplate.delete(idempotencyKey("1.2")))
                .willThrow(new ConnectionFailedException(GeneralErrorCode.CONNECTION_FAILED, "redis"));
        given(stringRedisTemplate.opsForValue()).willReturn(valueOperations);
        willThrow(storingFailure).given(valueOperations).set(idempotencyKey("1.2"), "", IDEMPOTENCY_TTL);

        // when
        ConnectionFailedException ex = assertThrows(ConnectionFailedException.class,
                () -> repository.removeIdempotencyMarker(testParentPostId, testCommentPath, testCommentAuthorId));

        // then
        assertThat(ex).isSameAs(storingFailure);
        assertThat(ex.getErrorCode()).isEqualTo(GeneralErrorCode.CONNECTION_FAILED);
    }

    @Test
    @DisplayName("두 키 계열에 캐시가 있으면 모두 제거하고 제거된 키 개수 long 반환")
    void testRemoveAll_givenKeysInBothFamilies_willReturnLong() {
        // given
        Cursor<String> idempotencyCursor = cursorOf(List.of(idempotencyKey("1"), idempotencyKey("1.2")));
        Cursor<String> siblingOrderCursor = cursorOf(List.of(counterKey("ROOT")));
        given(stringRedisTemplate.scan(argThat(scanPattern(IDEMPOTENCY_SCAN_PATTERN)))).willReturn(idempotencyCursor);
        given(stringRedisTemplate.scan(argThat(scanPattern(SIBLING_ORDER_SCAN_PATTERN)))).willReturn(siblingOrderCursor);
        List<List<String>> unlinkedBatches = recordUnlinkedBatches();

        // when
        long result = repository.removeAll();

        // then
        assertThat(result).isEqualTo(3L);
        assertThat(unlinkedBatches).containsExactly(
                List.of(idempotencyKey("1"), idempotencyKey("1.2")),
                List.of(counterKey("ROOT")));
        then(idempotencyCursor).should(times(1)).close();
        then(siblingOrderCursor).should(times(1)).close();
    }

    @Test
    @DisplayName("일괄 크기를 넘는 키가 있으면 일괄 크기 단위로 나누어 제거하고 제거된 키 개수 long 반환")
    void testRemoveAll_givenMoreKeysThanBatchSize_willReturnLong() {
        // given
        List<String> keys = IntStream.rangeClosed(1, SCAN_BATCH_SIZE + 1)
                .mapToObj(order -> idempotencyKey(String.valueOf(order)))
                .toList();
        Cursor<String> idempotencyCursor = cursorOf(keys);
        Cursor<String> siblingOrderCursor = cursorOf(List.of());
        given(stringRedisTemplate.scan(argThat(scanPattern(IDEMPOTENCY_SCAN_PATTERN)))).willReturn(idempotencyCursor);
        given(stringRedisTemplate.scan(argThat(scanPattern(SIBLING_ORDER_SCAN_PATTERN)))).willReturn(siblingOrderCursor);
        List<List<String>> unlinkedBatches = recordUnlinkedBatches();

        // when
        long result = repository.removeAll();

        // then
        assertThat(result).isEqualTo(SCAN_BATCH_SIZE + 1L);
        assertThat(unlinkedBatches).containsExactly(keys.subList(0, SCAN_BATCH_SIZE), keys.subList(SCAN_BATCH_SIZE, keys.size()));
    }

    @Test
    @DisplayName("일치하는 키가 없으면 삭제 없이 0을 long으로 반환")
    void testRemoveAll_givenNoMatchingKeys_willReturnLong() {
        // given
        Cursor<String> idempotencyCursor = cursorOf(List.of());
        Cursor<String> siblingOrderCursor = cursorOf(List.of());
        given(stringRedisTemplate.scan(argThat(scanPattern(IDEMPOTENCY_SCAN_PATTERN)))).willReturn(idempotencyCursor);
        given(stringRedisTemplate.scan(argThat(scanPattern(SIBLING_ORDER_SCAN_PATTERN)))).willReturn(siblingOrderCursor);

        // when
        long result = repository.removeAll();

        // then
        assertThat(result).isZero();
        then(stringRedisTemplate).should(never()).unlink(anyCollection());
    }

    @Test
    @DisplayName("게시글 식별자로 해당 게시글의 멱등성 마커와 형제 순서 카운터 제거 활동 수행")
    void testRemoveAllByPostId_givenParentPostId_willProcessAction() {
        // given
        Cursor<String> idempotencyCursor = cursorOf(List.of(idempotencyKey("1"), idempotencyKey("1.2")));
        Cursor<String> siblingOrderCursor = cursorOf(List.of(counterKey("ROOT"), counterKey("1")));
        given(stringRedisTemplate.scan(argThat(scanPattern("comment:idempotency:post:" + TEST_POST_ULID
                + ":comment-path:*:member-uuid:*")))).willReturn(idempotencyCursor);
        given(stringRedisTemplate.scan(argThat(scanPattern("comment:sibling-order:post:" + TEST_POST_ULID
                + ":parent:*")))).willReturn(siblingOrderCursor);
        List<List<String>> unlinkedBatches = recordUnlinkedBatches();

        // when
        repository.removeAllByPostId(testParentPostId);

        // then
        assertThat(unlinkedBatches).containsExactly(
                List.of(idempotencyKey("1"), idempotencyKey("1.2")),
                List.of(counterKey("ROOT"), counterKey("1")));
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

    // 호출 시점의 키 목록을 복사하여 기록
    private List<List<String>> recordUnlinkedBatches() {
        List<List<String>> unlinkedBatches = new ArrayList<>();
        given(stringRedisTemplate.unlink(anyCollection())).willAnswer(invocation -> {
            Collection<String> batch = invocation.getArgument(0);
            unlinkedBatches.add(List.copyOf(batch));
            return (long) batch.size();
        });
        return unlinkedBatches;
    }
}
