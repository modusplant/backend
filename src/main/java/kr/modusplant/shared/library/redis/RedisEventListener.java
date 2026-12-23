package kr.modusplant.shared.library.redis;

import kr.modusplant.domains.member.domain.event.MemberWithdrawEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import static kr.modusplant.shared.constant.AsyncExecutorName.REDIS_EXECUTOR;

@Component
@RequiredArgsConstructor
@Slf4j
public class RedisEventListener {
    private final StringRedisTemplate stringRedisTemplate;

    @Async(REDIS_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleMemberSearchHistoryRemove(MemberWithdrawEvent event) {
        try {
            stringRedisTemplate.unlink("searchHistory:member:%s".formatted(event.getMemberId()));
        } catch (Exception e) {
            log.error("[Redis] 회원의 검색 기록 제거 실패 - memberId = {}", event.getMemberId(), e);
        }
    }
}
