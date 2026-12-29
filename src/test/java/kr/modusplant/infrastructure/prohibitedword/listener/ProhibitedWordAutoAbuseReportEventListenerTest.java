package kr.modusplant.infrastructure.prohibitedword.listener;

import kr.modusplant.domains.comment.framework.outbound.jpa.repository.CommentJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordHolder;
import kr.modusplant.infrastructure.prohibitedword.common.util.event.CommentProhibitedWordMatchInspectedEventTestUtils;
import kr.modusplant.infrastructure.prohibitedword.common.util.event.PostProhibitedWordMatchInspectedEventTestUtils;
import kr.modusplant.infrastructure.prohibitedword.common.util.model.ProhibitedWordAnalysisResultTestUtils;
import kr.modusplant.infrastructure.prohibitedword.event.CommentProhibitedWordMatchInspectedEvent;
import kr.modusplant.infrastructure.prohibitedword.event.PostProhibitedWordMatchInspectedEvent;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordAnalysisResult;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository.AutoAbuseReportJpaStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.member.common.constant.ReportConstant.TEST_REPORT_ANALYZED_AT;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

class ProhibitedWordAutoAbuseReportEventListenerTest implements PostProhibitedWordMatchInspectedEventTestUtils,
        CommentProhibitedWordMatchInspectedEventTestUtils, ProhibitedWordAnalysisResultTestUtils {
    private static final long TIMEOUT_MS = 1000L;

    private final Semaphore adminSemaphore = Mockito.mock(Semaphore.class);
    private final ProhibitedWordHolder prohibitedWordHolder = Mockito.mock(ProhibitedWordHolder.class);
    private final AutoAbuseReportJpaStore autoAbuseReportJpaStore = Mockito.mock(AutoAbuseReportJpaStore.class);
    private final PostJpaRepository postJpaRepository = Mockito.mock(PostJpaRepository.class);
    private final CommentJpaRepository commentJpaRepository = Mockito.mock(CommentJpaRepository.class);
    private final TransactionTemplate transactionTemplate = Mockito.mock(TransactionTemplate.class);
    private final ProhibitedWordAutoAbuseReportEventListener prohibitedWordAutoAbuseReportEventListener =
            new ProhibitedWordAutoAbuseReportEventListener(
                    adminSemaphore, prohibitedWordHolder, autoAbuseReportJpaStore, postJpaRepository,
                    commentJpaRepository, transactionTemplate);

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withBean("adminSemaphore", Semaphore.class, () -> adminSemaphore)
            .withBean(ProhibitedWordHolder.class, () -> prohibitedWordHolder)
            .withBean(AutoAbuseReportJpaStore.class, () -> autoAbuseReportJpaStore)
            .withBean(PostJpaRepository.class, () -> postJpaRepository)
            .withBean(CommentJpaRepository.class, () -> commentJpaRepository)
            .withBean(TransactionTemplate.class, () -> transactionTemplate)
            .withPropertyValues("app.semaphore.datasource.bulkhead.admin.timeout-ms=" + TIMEOUT_MS)
            .withUserConfiguration(ProhibitedWordAutoAbuseReportEventListener.class);

    private final ProhibitedWordAnalysisResult reportableAnalysisResult =
            createReportableProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT);
    private final ProhibitedWordAnalysisResult cleanAnalysisResult =
            createCleanProhibitedWordAnalysisResult(TEST_REPORT_ANALYZED_AT);

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws InterruptedException {
        ReflectionTestUtils.setField(prohibitedWordAutoAbuseReportEventListener, "timeoutMs", TIMEOUT_MS);
        given(adminSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);
        doAnswer(invocation -> {
            ((Consumer<TransactionStatus>) invocation.getArgument(0)).accept(Mockito.mock(TransactionStatus.class));
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
    }

    @Test
    @DisplayName("활성화된 설정으로 리스너 빈 등록 시 활동 수행")
    void testRegisterListenerBean_givenEnabledProperty_willProcessAction() {
        contextRunner.withPropertyValues("app.prohibited-word.auto-abuse-report.enabled=true")
                .run(context -> assertThat(context).hasSingleBean(ProhibitedWordAutoAbuseReportEventListener.class));
    }

    @Test
    @DisplayName("비활성화된 설정으로 리스너 빈 등록 시 활동 미수행")
    void testRegisterListenerBean_givenDisabledProperty_willNotProcessAction() {
        contextRunner.withPropertyValues("app.prohibited-word.auto-abuse-report.enabled=false")
                .run(context -> assertThat(context)
                        .hasNotFailed()
                        .doesNotHaveBean(ProhibitedWordAutoAbuseReportEventListener.class));
    }

    @Test
    @DisplayName("신고 대상으로 분석된 게시글 이벤트로 reflectAutoAbuseReport 호출 시 활동 수행")
    void testReflectAutoAbuseReport_givenReportablePostEvent_willProcessAction() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(testPostProhibitedWordMatchInspectedEvent.getMatches()))
                .willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);

        // when
        prohibitedWordAutoAbuseReportEventListener.reflectAutoAbuseReport(testPostProhibitedWordMatchInspectedEvent);

        // then
        verify(autoAbuseReportJpaStore).autoReportPostAbuse(TEST_POST_ULID, reportableAnalysisResult, true);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("정상으로 분석된 게시글 이벤트로 reflectAutoAbuseReport 호출 시 활동 수행")
    void testReflectAutoAbuseReport_givenCleanPostEvent_willProcessAction() {
        // given
        PostProhibitedWordMatchInspectedEvent event = PostProhibitedWordMatchInspectedEvent.create(TEST_POST_ULID, List.of(List.of()), false);
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(cleanAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);

        // when
        prohibitedWordAutoAbuseReportEventListener.reflectAutoAbuseReport(event);

        // then
        verify(autoAbuseReportJpaStore).autoReportPostAbuse(TEST_POST_ULID, cleanAnalysisResult, false);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("존재하지 않거나 삭제된 게시글의 이벤트로 reflectAutoAbuseReport 호출 시 활동 미수행")
    void testReflectAutoAbuseReport_givenNotFoundPostEvent_willNotProcessAction() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(false);

        // when
        prohibitedWordAutoAbuseReportEventListener.reflectAutoAbuseReport(testPostProhibitedWordMatchInspectedEvent);

        // then
        verifyNoInteractions(autoAbuseReportJpaStore);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("신고 대상으로 분석된 댓글 이벤트로 reflectAutoAbuseReport 호출 시 활동 수행")
    void testReflectAutoAbuseReport_givenReportableCommentEvent_willProcessAction() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(testCommentProhibitedWordMatchInspectedEvent.getMatches()))
                .willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(true);

        // when
        prohibitedWordAutoAbuseReportEventListener.reflectAutoAbuseReport(testCommentProhibitedWordMatchInspectedEvent);

        // then
        verify(autoAbuseReportJpaStore).autoReportCommentAbuse(TEST_POST_ULID, TEST_COMMENT_PATH, reportableAnalysisResult, true);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("정상으로 분석된 댓글 이벤트로 reflectAutoAbuseReport 호출 시 활동 수행")
    void testReflectAutoAbuseReport_givenCleanCommentEvent_willProcessAction() {
        // given
        CommentProhibitedWordMatchInspectedEvent event = CommentProhibitedWordMatchInspectedEvent.create(TEST_POST_ULID, TEST_COMMENT_PATH, List.of(List.of()), false);
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(cleanAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(true);

        // when
        prohibitedWordAutoAbuseReportEventListener.reflectAutoAbuseReport(event);

        // then
        verify(autoAbuseReportJpaStore).autoReportCommentAbuse(TEST_POST_ULID, TEST_COMMENT_PATH, cleanAnalysisResult, false);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("존재하지 않는 댓글의 이벤트로 reflectAutoAbuseReport 호출 시 활동 미수행")
    void testReflectAutoAbuseReport_givenNotFoundCommentEvent_willNotProcessAction() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(false);

        // when
        prohibitedWordAutoAbuseReportEventListener.reflectAutoAbuseReport(testCommentProhibitedWordMatchInspectedEvent);

        // then
        verifyNoInteractions(autoAbuseReportJpaStore);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("삭제된 게시글에 달린 댓글의 이벤트로 reflectAutoAbuseReport 호출 시 활동 미수행")
    void testReflectAutoAbuseReport_givenCommentEventOnDeletedPost_willNotProcessAction() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(false);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(true);

        // when
        prohibitedWordAutoAbuseReportEventListener.reflectAutoAbuseReport(testCommentProhibitedWordMatchInspectedEvent);

        // then
        verifyNoInteractions(autoAbuseReportJpaStore);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("세마포어 획득 시간 초과 시 reflectAutoAbuseReport 호출로 활동 미수행")
    void testReflectAutoAbuseReport_givenSemaphoreTimeout_willNotProcessAction() throws InterruptedException {
        // given
        given(adminSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(false);

        // when
        prohibitedWordAutoAbuseReportEventListener.reflectAutoAbuseReport(testPostProhibitedWordMatchInspectedEvent);

        // then
        verifyNoInteractions(prohibitedWordHolder, autoAbuseReportJpaStore);
        verify(adminSemaphore, never()).release();
    }

    @Test
    @DisplayName("세마포어 대기 중 인터럽트 발생 시 reflectAutoAbuseReport 호출로 활동 미수행")
    void testReflectAutoAbuseReport_givenInterrupt_willNotProcessAction() throws InterruptedException {
        // given
        given(adminSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willThrow(new InterruptedException());

        // when
        prohibitedWordAutoAbuseReportEventListener.reflectAutoAbuseReport(testPostProhibitedWordMatchInspectedEvent);

        // then
        assertTrue(Thread.interrupted());
        verifyNoInteractions(prohibitedWordHolder, autoAbuseReportJpaStore);
        verify(adminSemaphore, never()).release();
    }

    @Test
    @DisplayName("자동 신고 반영 중 예외 발생 시 reflectAutoAbuseReport 호출로 세마포어 반환")
    void testReflectAutoAbuseReport_givenException_willReleaseSemaphore() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        doThrow(new RuntimeException("Fail")).when(autoAbuseReportJpaStore).autoReportPostAbuse(any(), any(), anyBoolean());

        // when
        assertDoesNotThrow(() -> prohibitedWordAutoAbuseReportEventListener.reflectAutoAbuseReport(testPostProhibitedWordMatchInspectedEvent));

        // then
        verify(adminSemaphore).release();
    }
}
