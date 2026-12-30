package kr.modusplant.infrastructure.prohibitedword.listener;

import kr.modusplant.domains.comment.framework.outbound.jpa.repository.CommentJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordHolder;
import kr.modusplant.infrastructure.prohibitedword.event.*;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordAnalysisResult;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository.AutoAbuseReportJpaStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.Semaphore;

import static kr.modusplant.infrastructure.semaphore.SemaphoreUtils.acquireAndProcess;
import static kr.modusplant.shared.constant.AsyncExecutorName.PROHIBITED_WORD_EXECUTOR;

@Component
@ConditionalOnProperty(prefix = "app.prohibited-word.auto-abuse-report", name = "enabled", havingValue = "true")
@Slf4j
public class ProhibitedWordAutoAbuseReportEventListener {
    private static final String INTERRUPT_MESSAGE = "[Prohibited Word] 세마포어 대기 중 인터럽트 발생";
    private static final String TIMEOUT_MESSAGE = "[Prohibited Word] 벌크헤드 타임아웃 초과로 자동 신고 반영 스킵 - {}ms 초과";

    private final Semaphore adminSemaphore;
    private final ProhibitedWordHolder prohibitedWordHolder;
    private final AutoAbuseReportJpaStore autoAbuseReportJpaStore;
    private final PostJpaRepository postJpaRepository;
    private final CommentJpaRepository commentJpaRepository;
    private final TransactionTemplate transactionTemplate;
    private final ApplicationEventPublisher applicationEventPublisher;

    @Value("${app.semaphore.datasource.bulkhead.admin.timeout-ms}")
    private long timeoutMs;

    public ProhibitedWordAutoAbuseReportEventListener(@Qualifier("adminSemaphore") Semaphore adminSemaphore,
                                                      ProhibitedWordHolder prohibitedWordHolder,
                                                      AutoAbuseReportJpaStore autoAbuseReportJpaStore,
                                                      PostJpaRepository postJpaRepository,
                                                      CommentJpaRepository commentJpaRepository,
                                                      TransactionTemplate transactionTemplate,
                                                      ApplicationEventPublisher applicationEventPublisher) {
        this.adminSemaphore = adminSemaphore;
        this.prohibitedWordHolder = prohibitedWordHolder;
        this.autoAbuseReportJpaStore = autoAbuseReportJpaStore;
        this.postJpaRepository = postJpaRepository;
        this.commentJpaRepository = commentJpaRepository;
        this.transactionTemplate = transactionTemplate;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    @Async(PROHIBITED_WORD_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void analyzePostInspection(PostProhibitedWordMatchInspectedEvent event) {
        acquireAndProcess(
                adminSemaphore, timeoutMs,
                () -> {
                    ProhibitedWordAnalysisResult analysisResult = prohibitedWordHolder.analyzeProhibitedWord(event.getMatches());
                    transactionTemplate.executeWithoutResult(status -> {
                        if (!postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(event.getPostUlid())) {
                            log.warn("[Prohibited Word] 게시글이 없거나 삭제되어 자동 신고 반영 스킵 - postUlid = {}", event.getPostUlid());
                            return;
                        }
                        if (analysisResult.isReportable()) {
                            if (autoAbuseReportJpaStore.savePostAutoAbuseReport(event.getPostUlid(), analysisResult)) {
                                applicationEventPublisher.publishEvent(PostAutoAbuseReportEvent.create(event.getPostUlid()));
                            }
                        } else if (!event.isMaskCharacterPresent()
                                && autoAbuseReportJpaStore.deletePostAutoAbuseReport(
                                        event.getPostUlid(), analysisResult.analyzedAt())) {
                            applicationEventPublisher.publishEvent(PostAutoAbuseReportDeleteEvent.create(event.getPostUlid()));
                        }
                    });
                },
                log, INTERRUPT_MESSAGE, TIMEOUT_MESSAGE,
                "[Prohibited Word] 게시글 자동 신고 반영 실패 - postUlid = {}",
                event.getPostUlid()
        );
    }

    @Async(PROHIBITED_WORD_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void analyzeCommentInspection(CommentProhibitedWordMatchInspectedEvent event) {
        acquireAndProcess(
                adminSemaphore, timeoutMs,
                () -> {
                    ProhibitedWordAnalysisResult analysisResult = prohibitedWordHolder.analyzeProhibitedWord(event.getMatches());
                    transactionTemplate.executeWithoutResult(status -> {
                        if (!postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(event.getPostUlid())) {
                            log.warn("[Prohibited Word] 게시글이 없거나 삭제되어 댓글 자동 신고 반영 스킵 - postUlid = {}, path = {}",
                                    event.getPostUlid(), event.getPath());
                            return;
                        }
                        if (!commentJpaRepository.existsByPostUlidAndPath(event.getPostUlid(), event.getPath())) {
                            log.warn("[Prohibited Word] 댓글이 없어 자동 신고 반영 스킵 - postUlid = {}, path = {}",
                                    event.getPostUlid(), event.getPath());
                            return;
                        }
                        if (analysisResult.isReportable()) {
                            if (autoAbuseReportJpaStore.saveCommentAutoAbuseReport(
                                    event.getPostUlid(), event.getPath(), analysisResult)) {
                                applicationEventPublisher.publishEvent(
                                        CommentAutoAbuseReportEvent.create(event.getPostUlid(), event.getPath()));
                            }
                        } else if (!event.isMaskCharacterPresent()
                                && autoAbuseReportJpaStore.deleteCommentAutoAbuseReport(
                                        event.getPostUlid(), event.getPath(), analysisResult.analyzedAt())) {
                            applicationEventPublisher.publishEvent(
                                    CommentAutoAbuseReportDeleteEvent.create(event.getPostUlid(), event.getPath()));
                        }
                    });
                },
                log, INTERRUPT_MESSAGE, TIMEOUT_MESSAGE,
                "[Prohibited Word] 댓글 자동 신고 반영 실패 - postUlid = {}, path = {}",
                event.getPostUlid(), event.getPath()
        );
    }
}
