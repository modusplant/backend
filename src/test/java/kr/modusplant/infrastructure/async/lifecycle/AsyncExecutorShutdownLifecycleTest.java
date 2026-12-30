package kr.modusplant.infrastructure.async.lifecycle;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.springframework.boot.web.context.WebServerGracefulShutdownLifecycle;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.*;

class AsyncExecutorShutdownLifecycleTest {
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final ExecutorService firstExecutor = Mockito.mock(ExecutorService.class);
    private final ExecutorService secondExecutor = Mockito.mock(ExecutorService.class);

    private AsyncExecutorShutdownLifecycle createLifecycle(Duration timeout) {
        Map<String, ExecutorService> executors = new LinkedHashMap<>();
        executors.put("firstExecutor", firstExecutor);
        executors.put("secondExecutor", secondExecutor);
        return new AsyncExecutorShutdownLifecycle(List.of(executors), timeout);
    }

    @Test
    @DisplayName("작업이 마감 전에 끝나면 모든 실행기를 닫은 뒤 인터럽트 없이 종료 대기 활동 수행")
    void testStop_givenTasksFinishBeforeDeadline_willAwaitTerminationWithoutInterrupt() throws InterruptedException {
        // given
        AsyncExecutorShutdownLifecycle lifecycle = createLifecycle(TIMEOUT);
        given(firstExecutor.awaitTermination(anyLong(), eq(TimeUnit.NANOSECONDS))).willReturn(true);
        given(secondExecutor.awaitTermination(anyLong(), eq(TimeUnit.NANOSECONDS))).willReturn(true);

        // when
        lifecycle.stop();

        // then
        InOrder inOrder = inOrder(firstExecutor, secondExecutor);
        inOrder.verify(firstExecutor).shutdown();
        inOrder.verify(secondExecutor).shutdown();
        inOrder.verify(firstExecutor).awaitTermination(
                longThat(nanos -> nanos > 0 && nanos <= TIMEOUT.toNanos()), eq(TimeUnit.NANOSECONDS));
        inOrder.verify(secondExecutor).awaitTermination(
                longThat(nanos -> nanos > 0 && nanos <= TIMEOUT.toNanos()), eq(TimeUnit.NANOSECONDS));
        verify(firstExecutor, never()).shutdownNow();
        verify(secondExecutor, never()).shutdownNow();
    }

    @Test
    @DisplayName("앞선 실행기가 마감을 소진하면 다음 실행기를 기다리지 않고 강제 중단 활동 수행")
    void testStop_givenDeadlineSpentByPreviousExecutor_willShutdownNowWithoutWaiting() throws InterruptedException {
        // given
        AsyncExecutorShutdownLifecycle lifecycle = createLifecycle(Duration.ofMillis(10));
        willAnswer(invocation -> {
            Thread.sleep(50);
            return true;
        }).given(firstExecutor).awaitTermination(anyLong(), eq(TimeUnit.NANOSECONDS));
        given(secondExecutor.awaitTermination(0L, TimeUnit.NANOSECONDS)).willReturn(false);

        // when
        lifecycle.stop();

        // then
        verify(secondExecutor).awaitTermination(0L, TimeUnit.NANOSECONDS);
        verify(secondExecutor).shutdownNow();
        verify(firstExecutor, never()).shutdownNow();
    }

    @Test
    @DisplayName("앞 단계의 작업이 종료 중에 다음 단계의 실행기로 제출한 작업까지 완료하는 활동 수행")
    void testStop_givenTaskSubmittingToNextStage_willCompleteSubmittedTask() throws InterruptedException {
        // given
        ExecutorService submittingExecutor = Executors.newVirtualThreadPerTaskExecutor();
        ExecutorService receivingExecutor = Executors.newVirtualThreadPerTaskExecutor();
        AsyncExecutorShutdownLifecycle lifecycle = new AsyncExecutorShutdownLifecycle(
                List.of(Map.of("submittingExecutor", submittingExecutor), Map.of("receivingExecutor", receivingExecutor)),
                TIMEOUT);
        CountDownLatch startLatch = new CountDownLatch(1);
        AtomicBoolean isSubmittedTaskCompleted = new AtomicBoolean(false);
        submittingExecutor.execute(() -> {
            startLatch.countDown();
            while (!submittingExecutor.isShutdown()) {
                Thread.onSpinWait();
            }
            receivingExecutor.execute(() -> isSubmittedTaskCompleted.set(true));
        });
        startLatch.await();

        // when
        lifecycle.stop();

        // then
        assertThat(isSubmittedTaskCompleted).isTrue();
        assertThat(receivingExecutor.isTerminated()).isTrue();
    }

    @Test
    @DisplayName("앞 단계가 할당된 시간을 소진해도 다음 단계의 종료를 기다리는 활동 수행")
    void testStop_givenAllottedTimeSpentByPreviousStage_willAwaitNextStage() throws InterruptedException {
        // given
        AsyncExecutorShutdownLifecycle lifecycle = new AsyncExecutorShutdownLifecycle(
                List.of(Map.of("firstExecutor", firstExecutor), Map.of("secondExecutor", secondExecutor)),
                Duration.ofSeconds(1));
        willAnswer(invocation -> {
            TimeUnit.NANOSECONDS.sleep(invocation.getArgument(0));
            return false;
        }).given(firstExecutor).awaitTermination(anyLong(), eq(TimeUnit.NANOSECONDS));
        given(secondExecutor.awaitTermination(anyLong(), eq(TimeUnit.NANOSECONDS))).willReturn(true);

        // when
        lifecycle.stop();

        // then
        verify(firstExecutor).shutdownNow();
        verify(secondExecutor).awaitTermination(longThat(nanos -> nanos > 0), eq(TimeUnit.NANOSECONDS));
        verify(secondExecutor, never()).shutdownNow();
    }

    @Test
    @DisplayName("앞 단계가 일찍 끝나면 남은 시간까지 다음 단계의 종료를 기다리는 활동 수행")
    void testStop_givenPreviousStageFinishedEarly_willAwaitNextStageWithRemainingTime() throws InterruptedException {
        // given
        AsyncExecutorShutdownLifecycle lifecycle = new AsyncExecutorShutdownLifecycle(
                List.of(Map.of("firstExecutor", firstExecutor), Map.of("secondExecutor", secondExecutor)),
                TIMEOUT);
        long halfOfTimeout = TIMEOUT.toNanos() / 2;
        given(firstExecutor.awaitTermination(anyLong(), eq(TimeUnit.NANOSECONDS))).willReturn(true);
        given(secondExecutor.awaitTermination(anyLong(), eq(TimeUnit.NANOSECONDS))).willReturn(true);

        // when
        lifecycle.stop();

        // then
        verify(firstExecutor).awaitTermination(
                longThat(nanos -> nanos > 0 && nanos <= halfOfTimeout), eq(TimeUnit.NANOSECONDS));
        verify(secondExecutor).awaitTermination(
                longThat(nanos -> nanos > halfOfTimeout && nanos <= TIMEOUT.toNanos()), eq(TimeUnit.NANOSECONDS));
    }

    @Test
    @DisplayName("앞 단계가 마감을 소진하면 다음 단계의 실행기도 닫고 강제 중단하는 활동 수행")
    void testStop_givenDeadlineSpentByPreviousStage_willShutdownNowNextStage() throws InterruptedException {
        // given
        AsyncExecutorShutdownLifecycle lifecycle = new AsyncExecutorShutdownLifecycle(
                List.of(Map.of("firstExecutor", firstExecutor), Map.of("secondExecutor", secondExecutor)),
                Duration.ofMillis(10));
        willAnswer(invocation -> {
            Thread.sleep(50);
            return false;
        }).given(firstExecutor).awaitTermination(anyLong(), eq(TimeUnit.NANOSECONDS));
        given(secondExecutor.awaitTermination(0L, TimeUnit.NANOSECONDS)).willReturn(false);

        // when
        lifecycle.stop();

        // then
        InOrder inOrder = inOrder(firstExecutor, secondExecutor);
        inOrder.verify(firstExecutor).shutdown();
        inOrder.verify(firstExecutor).shutdownNow();
        inOrder.verify(secondExecutor).shutdown();
        inOrder.verify(secondExecutor).awaitTermination(0L, TimeUnit.NANOSECONDS);
        inOrder.verify(secondExecutor).shutdownNow();
    }

    @Test
    @DisplayName("대기 중 인터럽트되면 강제 중단하고 인터럽트 상태 복원 활동 수행")
    void testStop_givenInterruptedWhileAwaiting_willShutdownNowAndRestoreInterrupt() throws InterruptedException {
        // given
        AsyncExecutorShutdownLifecycle lifecycle = createLifecycle(TIMEOUT);
        given(firstExecutor.awaitTermination(anyLong(), eq(TimeUnit.NANOSECONDS)))
                .willThrow(new InterruptedException());
        given(secondExecutor.awaitTermination(anyLong(), eq(TimeUnit.NANOSECONDS))).willReturn(true);

        // when
        lifecycle.stop();

        // then
        verify(firstExecutor).shutdownNow();
        assertThat(Thread.interrupted()).isTrue();
    }

    @Test
    @DisplayName("시작 후 정지하면 실행 상태 false 반환")
    void testIsRunning_givenStartedThenStopped_willReturnFalse() throws InterruptedException {
        // given
        AsyncExecutorShutdownLifecycle lifecycle = createLifecycle(TIMEOUT);
        given(firstExecutor.awaitTermination(anyLong(), eq(TimeUnit.NANOSECONDS))).willReturn(true);
        given(secondExecutor.awaitTermination(anyLong(), eq(TimeUnit.NANOSECONDS))).willReturn(true);
        lifecycle.start();
        assertThat(lifecycle.isRunning()).isTrue();

        // when
        lifecycle.stop();

        // then
        assertThat(lifecycle.isRunning()).isFalse();
    }

    @Test
    @DisplayName("웹 서버 정지 단계와 Lettuce 연결 팩토리 단계 사이의 단계 반환")
    void testGetPhase_givenWebServerAndLettucePhases_willReturnPhaseBetweenThem() {
        assertThat(createLifecycle(TIMEOUT).getPhase())
                .isLessThan(WebServerGracefulShutdownLifecycle.SMART_LIFECYCLE_PHASE - 1024)
                .isGreaterThan(new LettuceConnectionFactory().getPhase());
    }
}
