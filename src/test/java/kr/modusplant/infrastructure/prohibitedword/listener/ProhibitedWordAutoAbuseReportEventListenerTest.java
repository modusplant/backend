package kr.modusplant.infrastructure.prohibitedword.listener;

import kr.modusplant.domains.comment.framework.outbound.jpa.repository.CommentJpaRepository;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.infrastructure.prohibitedword.ProhibitedWordHolder;
import kr.modusplant.infrastructure.prohibitedword.common.util.event.CommentProhibitedWordMatchInspectedEventTestUtils;
import kr.modusplant.infrastructure.prohibitedword.common.util.event.PostProhibitedWordMatchInspectedEventTestUtils;
import kr.modusplant.infrastructure.prohibitedword.common.util.model.ProhibitedWordAnalysisResultTestUtils;
import kr.modusplant.infrastructure.prohibitedword.event.*;
import kr.modusplant.infrastructure.prohibitedword.model.ProhibitedWordAnalysisResult;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository.AutoAbuseReportJpaStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ApplicationEventPublisher;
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
    private final ApplicationEventPublisher applicationEventPublisher = Mockito.mock(ApplicationEventPublisher.class);
    private final ProhibitedWordAutoAbuseReportEventListener prohibitedWordAutoAbuseReportEventListener =
            new ProhibitedWordAutoAbuseReportEventListener(
                    adminSemaphore, prohibitedWordHolder, autoAbuseReportJpaStore, postJpaRepository,
                    commentJpaRepository, transactionTemplate, applicationEventPublisher);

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
    @DisplayName("자동 신고 가능 분석으로 자동 신고가 저장되는 게시글 이벤트로 analyzePostInspection 호출 시 활동 수행")
    void testAnalyzePostInspection_givenReportableEvent_willProcessAction() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(testPostProhibitedWordMatchInspectedEvent.getMatches()))
                .willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(autoAbuseReportJpaStore.savePostAutoAbuseReport(TEST_POST_ULID, reportableAnalysisResult)).willReturn(true);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzePostInspection(testPostProhibitedWordMatchInspectedEvent);

        // then
        ArgumentCaptor<PostAutoAbuseReportEvent> eventCaptor = ArgumentCaptor.forClass(PostAutoAbuseReportEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPostUlid()).isEqualTo(TEST_POST_ULID);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("나중의 분석이 이미 저장된 게시글의 자동 신고 가능 분석으로 analyzePostInspection 호출 시 활동 미수행")
    void testAnalyzePostInspection_givenReportableEventWithoutChange_willNotProcessAction() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(autoAbuseReportJpaStore.savePostAutoAbuseReport(TEST_POST_ULID, reportableAnalysisResult)).willReturn(false);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzePostInspection(testPostProhibitedWordMatchInspectedEvent);

        // then
        verify(autoAbuseReportJpaStore).savePostAutoAbuseReport(TEST_POST_ULID, reportableAnalysisResult);
        verifyNoInteractions(applicationEventPublisher);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("자동 신고 청소 분석으로 자동 신고가 삭제되는 게시글 이벤트로 analyzePostInspection 호출 시 활동 수행")
    void testAnalyzePostInspection_givenCleanEvent_willProcessAction() {
        // given
        PostProhibitedWordMatchInspectedEvent event = PostProhibitedWordMatchInspectedEvent.create(TEST_POST_ULID, List.of(List.of()), false);
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(cleanAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(autoAbuseReportJpaStore.deletePostAutoAbuseReport(TEST_POST_ULID, cleanAnalysisResult.analyzedAt())).willReturn(true);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzePostInspection(event);

        // then
        ArgumentCaptor<PostAutoAbuseReportDeleteEvent> eventCaptor = ArgumentCaptor.forClass(PostAutoAbuseReportDeleteEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPostUlid()).isEqualTo(TEST_POST_ULID);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("삭제할 자동 신고가 없는 게시글의 자동 신고 청소 분석으로 analyzePostInspection 호출 시 활동 미수행")
    void testAnalyzePostInspection_givenCleanEventWithoutChange_willNotProcessAction() {
        // given
        PostProhibitedWordMatchInspectedEvent event = PostProhibitedWordMatchInspectedEvent.create(TEST_POST_ULID, List.of(List.of()), false);
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(cleanAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(autoAbuseReportJpaStore.deletePostAutoAbuseReport(TEST_POST_ULID, cleanAnalysisResult.analyzedAt())).willReturn(false);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzePostInspection(event);

        // then
        verify(autoAbuseReportJpaStore).deletePostAutoAbuseReport(TEST_POST_ULID, cleanAnalysisResult.analyzedAt());
        verifyNoInteractions(applicationEventPublisher);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("마스크 문자가 남은 게시글의 자동 신고 청소 분석으로 analyzePostInspection 호출 시 활동 미수행")
    void testAnalyzePostInspection_givenCleanEventWithMaskCharacter_willNotProcessAction() {
        // given
        PostProhibitedWordMatchInspectedEvent event = PostProhibitedWordMatchInspectedEvent.create(TEST_POST_ULID, List.of(List.of()), true);
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(cleanAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzePostInspection(event);

        // then
        verifyNoInteractions(autoAbuseReportJpaStore, applicationEventPublisher);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("존재하지 않거나 삭제된 게시글의 이벤트로 analyzePostInspection 호출 시 활동 미수행")
    void testAnalyzePostInspection_givenNotFoundPostEvent_willNotProcessAction() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(false);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzePostInspection(testPostProhibitedWordMatchInspectedEvent);

        // then
        verifyNoInteractions(autoAbuseReportJpaStore, applicationEventPublisher);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("자동 신고 가능 분석으로 자동 신고가 저장되는 댓글 이벤트로 analyzeCommentInspection 호출 시 활동 수행")
    void testAnalyzeCommentInspection_givenReportableEvent_willProcessAction() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(testCommentProhibitedWordMatchInspectedEvent.getMatches()))
                .willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(true);
        given(autoAbuseReportJpaStore.saveCommentAutoAbuseReport(TEST_POST_ULID, TEST_COMMENT_PATH, reportableAnalysisResult)).willReturn(true);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzeCommentInspection(testCommentProhibitedWordMatchInspectedEvent);

        // then
        ArgumentCaptor<CommentAutoAbuseReportEvent> eventCaptor = ArgumentCaptor.forClass(CommentAutoAbuseReportEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPostUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(eventCaptor.getValue().getPath()).isEqualTo(TEST_COMMENT_PATH);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("나중의 분석이 이미 저장된 댓글의 자동 신고 가능 분석으로 analyzeCommentInspection 호출 시 활동 미수행")
    void testAnalyzeCommentInspection_givenReportableEventWithoutChange_willNotProcessAction() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(true);
        given(autoAbuseReportJpaStore.saveCommentAutoAbuseReport(TEST_POST_ULID, TEST_COMMENT_PATH, reportableAnalysisResult)).willReturn(false);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzeCommentInspection(testCommentProhibitedWordMatchInspectedEvent);

        // then
        verify(autoAbuseReportJpaStore).saveCommentAutoAbuseReport(TEST_POST_ULID, TEST_COMMENT_PATH, reportableAnalysisResult);
        verifyNoInteractions(applicationEventPublisher);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("자동 신고 청소 분석으로 자동 신고가 삭제되는 댓글 이벤트로 analyzeCommentInspection 호출 시 활동 수행")
    void testAnalyzeCommentInspection_givenCleanEvent_willProcessAction() {
        // given
        CommentProhibitedWordMatchInspectedEvent event = CommentProhibitedWordMatchInspectedEvent.create(TEST_POST_ULID, TEST_COMMENT_PATH, List.of(List.of()), false);
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(cleanAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(true);
        given(autoAbuseReportJpaStore.deleteCommentAutoAbuseReport(TEST_POST_ULID, TEST_COMMENT_PATH, cleanAnalysisResult.analyzedAt())).willReturn(true);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzeCommentInspection(event);

        // then
        ArgumentCaptor<CommentAutoAbuseReportDeleteEvent> eventCaptor = ArgumentCaptor.forClass(CommentAutoAbuseReportDeleteEvent.class);
        verify(applicationEventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().getPostUlid()).isEqualTo(TEST_POST_ULID);
        assertThat(eventCaptor.getValue().getPath()).isEqualTo(TEST_COMMENT_PATH);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("삭제할 자동 신고가 없는 댓글의 자동 신고 청소 분석으로 analyzeCommentInspection 호출 시 활동 미수행")
    void testAnalyzeCommentInspection_givenCleanEventWithoutChange_willNotProcessAction() {
        // given
        CommentProhibitedWordMatchInspectedEvent event = CommentProhibitedWordMatchInspectedEvent.create(TEST_POST_ULID, TEST_COMMENT_PATH, List.of(List.of()), false);
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(cleanAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(true);
        given(autoAbuseReportJpaStore.deleteCommentAutoAbuseReport(TEST_POST_ULID, TEST_COMMENT_PATH, cleanAnalysisResult.analyzedAt())).willReturn(false);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzeCommentInspection(event);

        // then
        verify(autoAbuseReportJpaStore).deleteCommentAutoAbuseReport(TEST_POST_ULID, TEST_COMMENT_PATH, cleanAnalysisResult.analyzedAt());
        verifyNoInteractions(applicationEventPublisher);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("마스크 문자가 남은 댓글의 자동 신고 청소 분석으로 analyzeCommentInspection 호출 시 활동 미수행")
    void testAnalyzeCommentInspection_givenCleanEventWithMaskCharacter_willNotProcessAction() {
        // given
        CommentProhibitedWordMatchInspectedEvent event = CommentProhibitedWordMatchInspectedEvent.create(TEST_POST_ULID, TEST_COMMENT_PATH, List.of(List.of()), true);
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(cleanAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(true);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzeCommentInspection(event);

        // then
        verifyNoInteractions(autoAbuseReportJpaStore, applicationEventPublisher);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("존재하지 않는 댓글의 이벤트로 analyzeCommentInspection 호출 시 활동 미수행")
    void testAnalyzeCommentInspection_givenNotFoundCommentEvent_willNotProcessAction() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(false);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzeCommentInspection(testCommentProhibitedWordMatchInspectedEvent);

        // then
        verifyNoInteractions(autoAbuseReportJpaStore, applicationEventPublisher);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("삭제된 게시글에 달린 댓글의 이벤트로 analyzeCommentInspection 호출 시 활동 미수행")
    void testAnalyzeCommentInspection_givenCommentEventOnDeletedPost_willNotProcessAction() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(false);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(true);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzeCommentInspection(testCommentProhibitedWordMatchInspectedEvent);

        // then
        verifyNoInteractions(autoAbuseReportJpaStore, applicationEventPublisher);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("트랜잭션이 콜백을 실행하지 않을 때 analyzePostInspection 호출 시 활동 미수행")
    void testAnalyzePostInspection_givenTransactionWithoutCallback_willNotProcessAction() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(reportableAnalysisResult);
        doNothing().when(transactionTemplate).executeWithoutResult(any());

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzePostInspection(testPostProhibitedWordMatchInspectedEvent);

        // then
        verifyNoInteractions(autoAbuseReportJpaStore, applicationEventPublisher);
    }

    @Test
    @DisplayName("세마포어 획득 시간 초과 시 analyzePostInspection 호출로 활동 미수행")
    void testAnalyzePostInspection_givenSemaphoreTimeout_willNotProcessAction() throws InterruptedException {
        // given
        given(adminSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(false);

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzePostInspection(testPostProhibitedWordMatchInspectedEvent);

        // then
        verifyNoInteractions(prohibitedWordHolder, autoAbuseReportJpaStore);
        verify(adminSemaphore, never()).release();
    }

    @Test
    @DisplayName("세마포어 대기 중 인터럽트 발생 시 analyzePostInspection 호출로 활동 미수행")
    void testAnalyzePostInspection_givenInterrupt_willNotProcessAction() throws InterruptedException {
        // given
        given(adminSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willThrow(new InterruptedException());

        // when
        prohibitedWordAutoAbuseReportEventListener.analyzePostInspection(testPostProhibitedWordMatchInspectedEvent);

        // then
        assertTrue(Thread.interrupted());
        verifyNoInteractions(prohibitedWordHolder, autoAbuseReportJpaStore);
        verify(adminSemaphore, never()).release();
    }

    @Test
    @DisplayName("자동 신고 반영 중 예외 발생 시 analyzePostInspection 호출로 세마포어 반환")
    void testAnalyzePostInspection_givenException_willReleaseSemaphore() {
        // given
        given(prohibitedWordHolder.analyzeProhibitedWord(any())).willReturn(reportableAnalysisResult);
        given(postJpaRepository.existsByUlidAndIsDeletedSoftlyFalse(TEST_POST_ULID)).willReturn(true);
        given(autoAbuseReportJpaStore.savePostAutoAbuseReport(any(), any())).willThrow(new RuntimeException("Fail"));

        // when
        assertDoesNotThrow(() -> prohibitedWordAutoAbuseReportEventListener.analyzePostInspection(testPostProhibitedWordMatchInspectedEvent));

        // then
        verifyNoInteractions(applicationEventPublisher);
        verify(adminSemaphore).release();
    }
}
