package kr.modusplant.infrastructure.prohibitedword.listener;

import kr.modusplant.domains.comment.framework.outbound.jpa.repository.CommentJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordHolder;
import kr.modusplant.infrastructure.prohibitedword.event.CommentProhibitedWordMatchInspectedEvent;
import kr.modusplant.infrastructure.prohibitedword.event.PostProhibitedWordMatchInspectedEvent;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordDetectionResult;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository.AutoAbuseReportJpaStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import static kr.modusplant.infrastructure.semaphore.SemaphoreHolder.getStaticAdminSemaphore;
import static kr.modusplant.infrastructure.semaphore.SemaphoreUtils.acquireAndProcess;
import static kr.modusplant.shared.constant.AsyncExecutorName.PROHIBITED_WORD_EXECUTOR;

@Component
@ConditionalOnProperty(prefix = "app.prohibited-word.auto-abuse-report", name = "enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class ProhibitedWordAutoAbuseReportEventListener {
    private static final String INTERRUPT_MESSAGE = "[Prohibited Word] 세마포어 대기 중 인터럽트 발생";
    private static final String TIMEOUT_MESSAGE = "[Prohibited Word] 벌크헤드 타임아웃 초과로 자동 신고 반영 스킵 - {}ms 초과";

    private final ProhibitedWordHolder prohibitedWordHolder;
    private final AutoAbuseReportJpaStore autoAbuseReportJpaStore;
    private final PostJpaRepository postJpaRepository;
    private final CommentJpaRepository commentJpaRepository;
    private final TransactionTemplate transactionTemplate;

    @Value("${app.semaphore.datasource.bulkhead.admin.timeout-ms}")
    private long timeoutMs;

    @Async(PROHIBITED_WORD_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void reflectAutoAbuseReport(PostProhibitedWordMatchInspectedEvent event) {
        acquireAndProcess(
                getStaticAdminSemaphore(), timeoutMs,
                () -> {
                    ProhibitedWordDetectionResult detectionResult = prohibitedWordHolder.detectProhibitedWord(event.getMatches());
                    transactionTemplate.executeWithoutResult(status -> {
                        if (!postJpaRepository.existsByUlid(event.getPostUlid())) {
                            log.warn("[Prohibited Word] 게시글이 없어 자동 신고 반영 스킵 - postUlid = {}", event.getPostUlid());
                            return;
                        }
                        autoAbuseReportJpaStore.autoReportPostAbuse(event.getPostUlid(), detectionResult);
                    });
                },
                log, INTERRUPT_MESSAGE, TIMEOUT_MESSAGE,
                "[Prohibited Word] 게시글 자동 신고 반영 실패 - postUlid = {}",
                event.getPostUlid()
        );
    }

    @Async(PROHIBITED_WORD_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void reflectAutoAbuseReport(CommentProhibitedWordMatchInspectedEvent event) {
        acquireAndProcess(
                getStaticAdminSemaphore(), timeoutMs,
                () -> {
                    ProhibitedWordDetectionResult detectionResult = prohibitedWordHolder.detectProhibitedWord(event.getMatches());
                    transactionTemplate.executeWithoutResult(status -> {
                        if (!commentJpaRepository.existsByPostUlidAndPath(event.getPostUlid(), event.getPath())) {
                            log.warn("[Prohibited Word] 댓글이 없어 자동 신고 반영 스킵 - postUlid = {}, path = {}",
                                    event.getPostUlid(), event.getPath());
                            return;
                        }
                        autoAbuseReportJpaStore.autoReportCommentAbuse(event.getPostUlid(), event.getPath(), detectionResult);
                    });
                },
                log, INTERRUPT_MESSAGE, TIMEOUT_MESSAGE,
                "[Prohibited Word] 댓글 자동 신고 반영 실패 - postUlid = {}, path = {}",
                event.getPostUlid(), event.getPath()
        );
    }
}
