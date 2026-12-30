package kr.modusplant.domains.member.adapter.listener;

import kr.modusplant.domains.member.adapter.helper.MemberValidationHelper;
import kr.modusplant.domains.member.domain.event.*;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectCommentId;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectCommentPath;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectPostId;
import kr.modusplant.domains.member.domain.vo.ReportTime;
import kr.modusplant.domains.member.usecase.port.repository.ActivitySubjectPostCacheRepository;
import kr.modusplant.domains.member.usecase.port.repository.ReportDashboardRepository;
import kr.modusplant.domains.post.domain.event.PostDeleteEvent;
import kr.modusplant.infrastructure.prohibitedword.event.CommentAutoAbuseReportDeleteEvent;
import kr.modusplant.infrastructure.prohibitedword.event.CommentAutoAbuseReportEvent;
import kr.modusplant.infrastructure.prohibitedword.event.PostAutoAbuseReportDeleteEvent;
import kr.modusplant.infrastructure.prohibitedword.event.PostAutoAbuseReportEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.Semaphore;

import static kr.modusplant.infrastructure.semaphore.SemaphoreUtils.acquireAndProcess;
import static kr.modusplant.shared.constant.AsyncExecutorName.MEMBER_DOMAIN_EXECUTOR;

@SuppressWarnings("LoggingSimilarMessage")
@Component
@Slf4j
public class MemberEventListener {
    private static final String INTERRUPT_MESSAGE = "[Member Domain] 세마포어 대기 중 인터럽트 발생";
    private static final String TIMEOUT_MESSAGE = "[Member Domain] 벌크헤드 타임아웃 초과로 회원 도메인 기능 스킵 - {}ms 초과";

    private final Semaphore adminSemaphore;
    private final MemberValidationHelper memberValidationHelper;
    private final ReportDashboardRepository reportDashboardRepository;
    private final ActivitySubjectPostCacheRepository activitySubjectPostCacheRepository;
    private final TransactionTemplate transactionTemplate;

    @Value("${app.semaphore.datasource.bulkhead.admin.timeout-ms}")
    private long timeoutMs;

    public MemberEventListener(@Qualifier("adminSemaphore") Semaphore adminSemaphore,
                               MemberValidationHelper memberValidationHelper,
                               ReportDashboardRepository reportDashboardRepository,
                               ActivitySubjectPostCacheRepository activitySubjectPostCacheRepository,
                               TransactionTemplate transactionTemplate) {
        this.adminSemaphore = adminSemaphore;
        this.memberValidationHelper = memberValidationHelper;
        this.reportDashboardRepository = reportDashboardRepository;
        this.activitySubjectPostCacheRepository = activitySubjectPostCacheRepository;
        this.transactionTemplate = transactionTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_ROLLBACK)
    public void removeChosenCommentCache(CommentChooseRollbackEvent event) {
        try {
            activitySubjectPostCacheRepository.removeChooseCacheByCommentId(
                    ActivitySubjectCommentId.create(
                            ActivitySubjectPostId.create(event.getPostUlid()),
                            ActivitySubjectCommentPath.create(event.getCommentPath())));
        } catch (Exception e) {
            log.error("[Member Domain] 댓글 채택 캐시 제거 실패 - postUlid = {}, commentPath = {}",
                    event.getPostUlid(), event.getCommentPath());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void removeChosenCommentCache(CommentAbuseReportApproveEvent event) {
        try {
            activitySubjectPostCacheRepository.removeChooseCacheByCommentId(
                    ActivitySubjectCommentId.create(
                            ActivitySubjectPostId.create(event.getPostUlid()),
                            ActivitySubjectCommentPath.create(event.getPath())));
        } catch (Exception e) {
            log.error("[Member Domain] 댓글 채택 캐시 제거 실패 - postUlid = {}, commentPath = {}",
                    event.getPostUlid(), event.getPath());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void removeChosenCommentCache(PostDeleteEvent event) {
        try {
            activitySubjectPostCacheRepository.removeChooseCacheByPostId(
                    ActivitySubjectPostId.create(event.getPostUlid()));
        } catch (Exception e) {
            log.error("[Member Domain] 삭제된 게시글의 댓글 채택 캐시 제거 실패 - postUlid = {}", event.getPostUlid(), e);
        }
    }

    @Async(MEMBER_DOMAIN_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void reflectReportDashboard(PostAbuseReportEvent event) {
        acquireAndProcess(
                adminSemaphore, timeoutMs,
                () -> transactionTemplate.executeWithoutResult(status -> {
                    ActivitySubjectPostId postId = ActivitySubjectPostId.create(event.getPostUlid());
                    ReportTime reportTime = ReportTime.create(event.getCreatedAt());
                    memberValidationHelper.validateIfActivitySubjectPostExists(postId);

                    reportDashboardRepository.reflectPostAbuseReport(postId, reportTime);
                }),
                log, INTERRUPT_MESSAGE, TIMEOUT_MESSAGE,
                "[Member Domain] 게시글 신고 대시보드 삽입 또는 갱신 실패 - postUlid = {}, createdAt = {}",
                event.getPostUlid(), event.getCreatedAt()
        );
    }

    @Async(MEMBER_DOMAIN_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void reflectReportDashboard(CommentAbuseReportEvent event) {
        acquireAndProcess(
                adminSemaphore, timeoutMs,
                () -> transactionTemplate.executeWithoutResult(status -> {
                    ActivitySubjectCommentId commentId =
                            ActivitySubjectCommentId.create(
                                    ActivitySubjectPostId.create(event.getPostUlid()),
                                    ActivitySubjectCommentPath.create(event.getPath()));
                    ReportTime reportTime = ReportTime.create(event.getCreatedAt());
                    memberValidationHelper.validateIfActivitySubjectCommentExists(commentId);

                    reportDashboardRepository.reflectCommentAbuseReport(commentId, reportTime);
                }),
                log, INTERRUPT_MESSAGE, TIMEOUT_MESSAGE,
                "[Member Domain] 댓글 신고 대시보드 삽입 또는 갱신 실패 - postUlid = {}, path = {}, createdAt = {}",
                event.getPostUlid(), event.getPath(), event.getCreatedAt()
        );
    }

    @Async(MEMBER_DOMAIN_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void reflectReportDashboard(PostAutoAbuseReportEvent event) {
        acquireAndProcess(
                adminSemaphore, timeoutMs,
                () -> transactionTemplate.executeWithoutResult(status -> {
                    ActivitySubjectPostId postId = ActivitySubjectPostId.create(event.getPostUlid());
                    reportDashboardRepository.markPostAsAutoDetected(postId);
                }),
                log, INTERRUPT_MESSAGE, TIMEOUT_MESSAGE,
                "[Member Domain] 게시글 신고 대시보드의 자동 신고 표시 실패 - postUlid = {}",
                event.getPostUlid()
        );
    }

    @Async(MEMBER_DOMAIN_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void reflectReportDashboard(PostAutoAbuseReportDeleteEvent event) {
        acquireAndProcess(
                adminSemaphore, timeoutMs,
                () -> transactionTemplate.executeWithoutResult(status -> {
                    ActivitySubjectPostId postId = ActivitySubjectPostId.create(event.getPostUlid());
                    reportDashboardRepository.unmarkPostAsAutoDetected(postId);
                }),
                log, INTERRUPT_MESSAGE, TIMEOUT_MESSAGE,
                "[Member Domain] 게시글 신고 대시보드의 자동 신고 표시 해제 실패 - postUlid = {}",
                event.getPostUlid()
        );
    }

    @Async(MEMBER_DOMAIN_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void reflectReportDashboard(CommentAutoAbuseReportEvent event) {
        acquireAndProcess(
                adminSemaphore, timeoutMs,
                () -> transactionTemplate.executeWithoutResult(status -> {
                    ActivitySubjectCommentId commentId =
                            ActivitySubjectCommentId.create(
                                    ActivitySubjectPostId.create(event.getPostUlid()),
                                    ActivitySubjectCommentPath.create(event.getPath()));
                    reportDashboardRepository.markCommentAsAutoDetected(commentId);
                }),
                log, INTERRUPT_MESSAGE, TIMEOUT_MESSAGE,
                "[Member Domain] 댓글 신고 대시보드의 자동 신고 표시 실패 - postUlid = {}, path = {}",
                event.getPostUlid(), event.getPath()
        );
    }

    @Async(MEMBER_DOMAIN_EXECUTOR)
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void reflectReportDashboard(CommentAutoAbuseReportDeleteEvent event) {
        acquireAndProcess(
                adminSemaphore, timeoutMs,
                () -> transactionTemplate.executeWithoutResult(status -> {
                    ActivitySubjectCommentId commentId =
                            ActivitySubjectCommentId.create(
                                    ActivitySubjectPostId.create(event.getPostUlid()),
                                    ActivitySubjectCommentPath.create(event.getPath()));
                    reportDashboardRepository.unmarkCommentAsAutoDetected(commentId);
                }),
                log, INTERRUPT_MESSAGE, TIMEOUT_MESSAGE,
                "[Member Domain] 댓글 신고 대시보드의 자동 신고 표시 해제 실패 - postUlid = {}, path = {}",
                event.getPostUlid(), event.getPath()
        );
    }
}
