package kr.modusplant.infrastructure.prohibitedword;

import kr.modusplant.domains.comment.framework.outbound.jpa.repository.CommentJpaRepository;
import kr.modusplant.domains.member.common.util.domain.vo.ActivitySubjectCommentIdTestUtils;
import kr.modusplant.domains.member.common.util.domain.vo.ActivitySubjectPostIdTestUtils;
import kr.modusplant.domains.post.framework.outbound.jpa.repository.PostJpaRepository;
import kr.modusplant.infrastructure.prohibitedword.common.util.ProhibitedWordDetectionResultTestUtils;
import kr.modusplant.infrastructure.prohibitedword.common.util.event.CommentProhibitedWordMatchInspectedEventTestUtils;
import kr.modusplant.infrastructure.prohibitedword.common.util.event.PostProhibitedWordMatchInspectedEventTestUtils;
import kr.modusplant.infrastructure.prohibitedword.persistence.jpa.repository.AutoAbuseReportJpaStore;
import kr.modusplant.shared.library.jackson.ObjectMapperHolder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static kr.modusplant.domains.comment.common.constant.CommentConstant.TEST_COMMENT_PATH;
import static kr.modusplant.domains.member.common.constant.ReportConstant.TEST_REPORT_DETECTED_AT;
import static kr.modusplant.domains.post.common.constant.PostConstant.TEST_POST_ULID;
import static kr.modusplant.shared.library.jackson.JacksonConfig.objectMapper;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

class ProhibitedWordEventListenerTest implements PostProhibitedWordMatchInspectedEventTestUtils,
        CommentProhibitedWordMatchInspectedEventTestUtils, ProhibitedWordDetectionResultTestUtils,
        ActivitySubjectPostIdTestUtils, ActivitySubjectCommentIdTestUtils {
    private static final long TIMEOUT_MS = 1000L;

    @SuppressWarnings("unused")
    private final ObjectMapperHolder objectMapperHolder = new ObjectMapperHolder(objectMapper());

    private final Semaphore adminSemaphore = Mockito.mock(Semaphore.class);
    private final ProhibitedWordHolder prohibitedWordHolder = Mockito.mock(ProhibitedWordHolder.class);
    private final AutoAbuseReportJpaStore autoAbuseReportJpaStore = Mockito.mock(AutoAbuseReportJpaStore.class);
    private final PostJpaRepository postJpaRepository = Mockito.mock(PostJpaRepository.class);
    private final CommentJpaRepository commentJpaRepository = Mockito.mock(CommentJpaRepository.class);
    private final TransactionTemplate transactionTemplate = Mockito.mock(TransactionTemplate.class);
    private final ProhibitedWordEventListener prohibitedWordEventListener = new ProhibitedWordEventListener(
            adminSemaphore, prohibitedWordHolder, autoAbuseReportJpaStore, postJpaRepository, commentJpaRepository,
            transactionTemplate);

    private final ProhibitedWordDetectionResult reportableDetectionResult =
            createReportableProhibitedWordDetectionResult(TEST_REPORT_DETECTED_AT);
    private final ProhibitedWordDetectionResult cleanDetectionResult =
            createCleanProhibitedWordDetectionResult(TEST_REPORT_DETECTED_AT);

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws InterruptedException {
        ReflectionTestUtils.setField(prohibitedWordEventListener, "timeoutMs", TIMEOUT_MS);
        given(adminSemaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);
        doAnswer(invocation -> {
            ((Consumer<TransactionStatus>) invocation.getArgument(0)).accept(Mockito.mock(TransactionStatus.class));
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
    }

    @Test
    @DisplayName("신고 대상으로 탐지된 게시글 이벤트로 reflectAutoAbuseReport 호출 시 활동 수행")
    void testReflectAutoAbuseReport_givenReportablePostEvent_willProcessAction() {
        // given
        given(prohibitedWordHolder.detectProhibitedWord(testPostProhibitedWordMatchInspectedEvent.getMatches()))
                .willReturn(reportableDetectionResult);
        given(postJpaRepository.existsByUlid(TEST_POST_ULID)).willReturn(true);

        // when
        prohibitedWordEventListener.reflectAutoAbuseReport(testPostProhibitedWordMatchInspectedEvent);

        // then
        verify(autoAbuseReportJpaStore).autoReportPostAbuse(testActivitySubjectPostId, reportableDetectionResult);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("정상으로 탐지된 게시글 이벤트로 reflectAutoAbuseReport 호출 시 활동 수행")
    void testReflectAutoAbuseReport_givenCleanPostEvent_willProcessAction() {
        // given
        given(prohibitedWordHolder.detectProhibitedWord(any())).willReturn(cleanDetectionResult);
        given(postJpaRepository.existsByUlid(TEST_POST_ULID)).willReturn(true);

        // when
        prohibitedWordEventListener.reflectAutoAbuseReport(testPostProhibitedWordMatchInspectedEvent);

        // then
        verify(autoAbuseReportJpaStore).autoReportPostAbuse(testActivitySubjectPostId, cleanDetectionResult);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("탐지가 비활성화된 게시글 이벤트로 reflectAutoAbuseReport 호출 시 활동 미수행")
    void testReflectAutoAbuseReport_givenDisabledPostEvent_willNotProcessAction() {
        // given
        given(prohibitedWordHolder.detectProhibitedWord(any())).willReturn(ProhibitedWordDetectionResult.DISABLED);

        // when
        prohibitedWordEventListener.reflectAutoAbuseReport(testPostProhibitedWordMatchInspectedEvent);

        // then
        verifyNoInteractions(transactionTemplate, postJpaRepository, autoAbuseReportJpaStore);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("존재하지 않는 게시글의 이벤트로 reflectAutoAbuseReport 호출 시 활동 미수행")
    void testReflectAutoAbuseReport_givenNotFoundPostEvent_willNotProcessAction() {
        // given
        given(prohibitedWordHolder.detectProhibitedWord(any())).willReturn(reportableDetectionResult);
        given(postJpaRepository.existsByUlid(TEST_POST_ULID)).willReturn(false);

        // when
        prohibitedWordEventListener.reflectAutoAbuseReport(testPostProhibitedWordMatchInspectedEvent);

        // then
        verifyNoInteractions(autoAbuseReportJpaStore);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("신고 대상으로 탐지된 댓글 이벤트로 reflectAutoAbuseReport 호출 시 활동 수행")
    void testReflectAutoAbuseReport_givenReportableCommentEvent_willProcessAction() {
        // given
        given(prohibitedWordHolder.detectProhibitedWord(testCommentProhibitedWordMatchInspectedEvent.getMatches()))
                .willReturn(reportableDetectionResult);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(true);

        // when
        prohibitedWordEventListener.reflectAutoAbuseReport(testCommentProhibitedWordMatchInspectedEvent);

        // then
        verify(autoAbuseReportJpaStore).autoReportCommentAbuse(testActivitySubjectCommentId, reportableDetectionResult);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("정상으로 탐지된 댓글 이벤트로 reflectAutoAbuseReport 호출 시 활동 수행")
    void testReflectAutoAbuseReport_givenCleanCommentEvent_willProcessAction() {
        // given
        given(prohibitedWordHolder.detectProhibitedWord(any())).willReturn(cleanDetectionResult);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(true);

        // when
        prohibitedWordEventListener.reflectAutoAbuseReport(testCommentProhibitedWordMatchInspectedEvent);

        // then
        verify(autoAbuseReportJpaStore).autoReportCommentAbuse(testActivitySubjectCommentId, cleanDetectionResult);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("탐지가 비활성화된 댓글 이벤트로 reflectAutoAbuseReport 호출 시 활동 미수행")
    void testReflectAutoAbuseReport_givenDisabledCommentEvent_willNotProcessAction() {
        // given
        given(prohibitedWordHolder.detectProhibitedWord(any())).willReturn(ProhibitedWordDetectionResult.DISABLED);

        // when
        prohibitedWordEventListener.reflectAutoAbuseReport(testCommentProhibitedWordMatchInspectedEvent);

        // then
        verifyNoInteractions(transactionTemplate, commentJpaRepository, autoAbuseReportJpaStore);
        verify(adminSemaphore).release();
    }

    @Test
    @DisplayName("존재하지 않는 댓글의 이벤트로 reflectAutoAbuseReport 호출 시 활동 미수행")
    void testReflectAutoAbuseReport_givenNotFoundCommentEvent_willNotProcessAction() {
        // given
        given(prohibitedWordHolder.detectProhibitedWord(any())).willReturn(reportableDetectionResult);
        given(commentJpaRepository.existsByPostUlidAndPath(TEST_POST_ULID, TEST_COMMENT_PATH)).willReturn(false);

        // when
        prohibitedWordEventListener.reflectAutoAbuseReport(testCommentProhibitedWordMatchInspectedEvent);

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
        prohibitedWordEventListener.reflectAutoAbuseReport(testPostProhibitedWordMatchInspectedEvent);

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
        prohibitedWordEventListener.reflectAutoAbuseReport(testPostProhibitedWordMatchInspectedEvent);

        // then
        assertTrue(Thread.interrupted());
        verifyNoInteractions(prohibitedWordHolder, autoAbuseReportJpaStore);
        verify(adminSemaphore, never()).release();
    }

    @Test
    @DisplayName("자동 신고 반영 중 예외 발생 시 reflectAutoAbuseReport 호출로 세마포어 반환")
    void testReflectAutoAbuseReport_givenException_willReleaseSemaphore() {
        // given
        given(prohibitedWordHolder.detectProhibitedWord(any())).willReturn(reportableDetectionResult);
        given(postJpaRepository.existsByUlid(TEST_POST_ULID)).willReturn(true);
        doThrow(new RuntimeException("Fail")).when(autoAbuseReportJpaStore).autoReportPostAbuse(any(), any());

        // when
        assertDoesNotThrow(() -> prohibitedWordEventListener.reflectAutoAbuseReport(testPostProhibitedWordMatchInspectedEvent));

        // then
        verify(adminSemaphore).release();
    }
}
