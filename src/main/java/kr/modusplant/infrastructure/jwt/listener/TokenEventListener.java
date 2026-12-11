package kr.modusplant.infrastructure.jwt.listener;

import kr.modusplant.infrastructure.jwt.task.AccessTokenBlacklistTask;
import kr.modusplant.infrastructure.jwt.service.TokenService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import static kr.modusplant.shared.constant.AsyncExecutorName.JWT_EXECUTOR;

@Component
@RequiredArgsConstructor
@Slf4j
public class TokenEventListener {
    private final TokenService tokenService;

    @Async(JWT_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleAccessTokenBlacklist(AccessTokenBlacklistTask task) {
        try {
            tokenService.blacklistAccessToken(task.getAccessToken());
        } catch (Exception e) {
            log.error("[JWT] 접근 토큰 블랙리스팅 실패", e);
        }
    }
}
