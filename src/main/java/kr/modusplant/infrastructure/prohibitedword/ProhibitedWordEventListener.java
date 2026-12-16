package kr.modusplant.infrastructure.prohibitedword;

import kr.modusplant.domains.comment.framework.outbound.jpa.repository.CommentJpaRepository;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectCommentId;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectCommentPath;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectPostId;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.infrastructure.prohibitedword.event.CommentProhibitedWordMatchInspectedEvent;
import kr.modusplant.infrastructure.prohibitedword.event.PostProhibitedWordMatchInspectedEvent;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository.AutoAbuseReportJpaStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

import static kr.modusplant.shared.constant.AsyncExecutorName.PROHIBITED_WORD_EXECUTOR;

@Component
@Slf4j
public class ProhibitedWordEventListener {
    private final Semaphore adminSemaphore;
    private final ProhibitedWordHolder prohibitedWordHolder;
    private final AutoAbuseReportJpaStore autoAbuseReportJpaStore;
    private final PostJpaRepository postJpaRepository;
    private final CommentJpaRepository commentJpaRepository;
    private final TransactionTemplate transactionTemplate;

    @Value("${app.semaphore.datasource.bulkhead.admin.timeout-ms}")
    private long timeoutMs;

    public ProhibitedWordEventListener(@Qualifier("adminSemaphore") Semaphore adminSemaphore,
                                       ProhibitedWordHolder prohibitedWordHolder,
                                       AutoAbuseReportJpaStore autoAbuseReportJpaStore,
                                       PostJpaRepository postJpaRepository,
                                       CommentJpaRepository commentJpaRepository,
                                       TransactionTemplate transactionTemplate) {
        this.adminSemaphore = adminSemaphore;
        this.prohibitedWordHolder = prohibitedWordHolder;
        this.autoAbuseReportJpaStore = autoAbuseReportJpaStore;
        this.postJpaRepository = postJpaRepository;
        this.commentJpaRepository = commentJpaRepository;
        this.transactionTemplate = transactionTemplate;
    }

    @Async(PROHIBITED_WORD_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void reflectAutoAbuseReport(PostProhibitedWordMatchInspectedEvent event) {
        acquireAndProcess(
                () -> {
                    ProhibitedWordDetectionResult detectionResult = prohibitedWordHolder.detectProhibitedWord(event.getMatches());
                    if (detectionResult.isDisabled()) {
                        return;
                    }
                    ActivitySubjectPostId postId = ActivitySubjectPostId.create(event.getPostUlid());
                    transactionTemplate.executeWithoutResult(status -> {
                        if (!postJpaRepository.existsByUlid(event.getPostUlid())) {
                            log.warn("[Prohibited Word] 게시글이 없어 자동 신고 반영 스킵 - postUlid = {}", event.getPostUlid());
                            return;
                        }
                        autoAbuseReportJpaStore.autoReportPostAbuse(postId, detectionResult);
                    });
                },
                "[Prohibited Word] 게시글 자동 신고 반영 실패 - postUlid = {}",
                event.getPostUlid()
        );
    }

    @Async(PROHIBITED_WORD_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void reflectAutoAbuseReport(CommentProhibitedWordMatchInspectedEvent event) {
        acquireAndProcess(
                () -> {
                    ProhibitedWordDetectionResult detectionResult = prohibitedWordHolder.detectProhibitedWord(event.getMatches());
                    if (detectionResult.isDisabled()) {
                        return;
                    }
                    ActivitySubjectCommentId commentId =
                            ActivitySubjectCommentId.create(
                                    ActivitySubjectPostId.create(event.getPostUlid()),
                                    ActivitySubjectCommentPath.create(event.getPath()));
                    transactionTemplate.executeWithoutResult(status -> {
                        if (!commentJpaRepository.existsByPostUlidAndPath(event.getPostUlid(), event.getPath())) {
                            log.warn("[Prohibited Word] 댓글이 없어 자동 신고 반영 스킵 - postUlid = {}, path = {}",
                                    event.getPostUlid(), event.getPath());
                            return;
                        }
                        autoAbuseReportJpaStore.autoReportCommentAbuse(commentId, detectionResult);
                    });
                },
                "[Prohibited Word] 댓글 자동 신고 반영 실패 - postUlid = {}, path = {}",
                event.getPostUlid(), event.getPath()
        );
    }

    private void acquireAndProcess(Runnable task, String errorMsg, Object... args) {
        boolean acquired;
        try {
            acquired = adminSemaphore.tryAcquire(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("[Prohibited Word] 세마포어 대기 중 인터럽트 발생");
            return;
        }

        try {
            if (!acquired) {
                log.warn("[Prohibited Word] 벌크헤드 타임아웃 초과로 자동 신고 반영 스킵 - {}ms 초과", timeoutMs);
                return;
            }
            task.run();
        } catch (Exception e) {
            Object[] newArgs = Arrays.copyOf(args, args.length + 1);
            newArgs[args.length] = e;
            log.error(errorMsg, newArgs);
        } finally {
            if (acquired) {
                adminSemaphore.release();
            }
        }
    }
}
