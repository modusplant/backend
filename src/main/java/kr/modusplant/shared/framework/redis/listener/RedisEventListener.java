package kr.modusplant.shared.framework.redis.listener;

import kr.modusplant.domains.member.domain.event.MemberWithdrawEvent;
import kr.modusplant.domains.member.domain.event.MemberWithdrawPublishedPostBatchEvent;
import kr.modusplant.shared.framework.redis.RedisUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Arrays;

@Component
@RequiredArgsConstructor
@Slf4j
public class RedisEventListener {
    private final StringRedisTemplate stringRedisTemplate;

    @Async("redisExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleRecentlyViewPostRemove(MemberWithdrawPublishedPostBatchEvent event) {
        try {
            RedisUtils.removeZSetValuesInBatch(
                    stringRedisTemplate, "recentlyView:member:*:posts", Arrays.asList(event.getPublishedPostUlids()));
        } catch (Exception e) {
            log.error("[Redis] 최근에 본 게시글 제거 실패 - postIds = {}", event.getPublishedPostUlids(), e);
        }
    }

    @Async("redisExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleRecentlyViewMemberRemove(MemberWithdrawEvent event) {
        try {
            stringRedisTemplate.unlink("recentlyView:member:%s:posts".formatted(event.getMemberId()));
        } catch (Exception e) {
            log.error("[Redis] 회원의 최근에 본 게시글 제거 실패 - memberId = {}", event.getMemberId(), e);
        }
    }

    @Async("redisExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleMemberSearchHistoryRemove(MemberWithdrawEvent event) {
        try {
            stringRedisTemplate.unlink("searchHistory:member:%s".formatted(event.getMemberId()));
        } catch (Exception e) {
            log.error("[Redis] 회원의 검색 기록 제거 실패 - memberId = {}", event.getMemberId(), e);
        }
    }

    @Async("redisExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handlePostViewCountRemove(MemberWithdrawPublishedPostBatchEvent event) {
        try {
            stringRedisTemplate.unlink(
                    Arrays.stream(event.getPublishedPostUlids())
                            .map("viewCount:comm_post:%s:view_count"::formatted)
                            .toList());
        } catch (Exception e) {
            log.error("[Redis] 게시글 조회수 제거 실패 - postIds = {}", event.getPublishedPostUlids(), e);
        }
    }
}
