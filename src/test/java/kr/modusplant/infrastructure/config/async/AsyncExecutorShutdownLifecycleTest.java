package kr.modusplant.infrastructure.config.async;

import kr.modusplant.infrastructure.async.AsyncExecutorShutdownLifecycle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.springframework.boot.web.context.WebServerGracefulShutdownLifecycle;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.longThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class AsyncExecutorShutdownLifecycleTest {
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final ExecutorService firstExecutor = Mockito.mock(ExecutorService.class);
    private final ExecutorService secondExecutor = Mockito.mock(ExecutorService.class);

    private AsyncExecutorShutdownLifecycle createLifecycle(Duration timeout) {
        Map<String, ExecutorService> executors = new LinkedHashMap<>();
        executors.put("firstExecutor", firstExecutor);
        executors.put("secondExecutor", secondExecutor);
        return new AsyncExecutorShutdownLifecycle(executors, timeout);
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
