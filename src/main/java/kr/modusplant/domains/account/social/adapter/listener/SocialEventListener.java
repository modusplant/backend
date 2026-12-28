package kr.modusplant.domains.account.social.adapter.listener;

import kr.modusplant.domains.account.social.domain.task.SocialAccessRevokeTask;
import kr.modusplant.domains.account.social.domain.vo.enums.SocialProvider;
import kr.modusplant.domains.account.social.usecase.port.client.SocialAuthClientFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.Locale;

import static kr.modusplant.shared.constant.AsyncExecutorName.SOCIAL_DOMAIN_EXECUTOR;

@Component
@RequiredArgsConstructor
@Slf4j
public class SocialEventListener {
    private final SocialAuthClientFactory clientFactory;

    @Async(SOCIAL_DOMAIN_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleSocialAccessRevoke(SocialAccessRevokeTask task) {
        try {
            clientFactory.getClient(SocialProvider.valueOf(task.getAuthProvider().toUpperCase(Locale.ROOT)))
                    .revokeAccess(task.getSocialAccessToken());
        } catch (Exception e) {
            log.error("[Social Domain] 소셜 계정 연결 해제 실패 - accountId = {}, authProvider = {}",
                    task.getAccountId(), task.getAuthProvider(), e);
        }
    }
}
