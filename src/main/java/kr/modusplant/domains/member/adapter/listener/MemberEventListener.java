package kr.modusplant.domains.member.adapter.listener;

import kr.modusplant.domains.member.adapter.helper.MemberValidationHelper;
import kr.modusplant.domains.member.domain.event.CommentAbuseReportApproveEvent;
import kr.modusplant.domains.member.domain.event.CommentAbuseReportEvent;
import kr.modusplant.domains.member.domain.event.CommentChooseRollbackEvent;
import kr.modusplant.domains.member.domain.event.MemberWithdrawEvent;
import kr.modusplant.domains.member.domain.event.PostAbuseReportEvent;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectCommentId;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectCommentPath;
import kr.modusplant.domains.member.domain.vo.ActivitySubjectPostId;
import kr.modusplant.domains.member.domain.vo.ReportTime;
import kr.modusplant.domains.member.usecase.port.repository.ActivitySubjectPostCacheRepository;
import kr.modusplant.domains.member.usecase.port.repository.ReportDashboardRepository;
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
            activitySubjectPostCacheRepository.removeChooseCache(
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
            activitySubjectPostCacheRepository.removeChooseCache(
                    ActivitySubjectCommentId.create(
                            ActivitySubjectPostId.create(event.getPostUlid()),
                            ActivitySubjectCommentPath.create(event.getPath())));
        } catch (Exception e) {
            log.error("[Member Domain] 댓글 채택 캐시 제거 실패 - postUlid = {}, commentPath = {}",
                    event.getPostUlid(), event.getPath());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void removeChosenCommentCaches(MemberWithdrawEvent event) {
        event.getChosenCommentPathsByPostUlid().forEach((postUlid, commentPath) -> {
            try {
                activitySubjectPostCacheRepository.removeChooseCache(
                        ActivitySubjectCommentId.create(
                                ActivitySubjectPostId.create(postUlid),
                                ActivitySubjectCommentPath.create(commentPath)));
            } catch (Exception e) {
                log.error("[Member Domain] 댓글 채택 캐시 제거 실패 - postUlid = {}, commentPath = {}",
                        postUlid, commentPath);
            }
        });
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
}
