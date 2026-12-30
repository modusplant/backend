package kr.modusplant.infrastructure.async;

import kr.modusplant.infrastructure.async.lifecycle.AsyncExecutorShutdownLifecycle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.autoconfigure.context.LifecycleProperties;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;

class AsyncConfigTest {
    private final AsyncConfig asyncConfig = Mockito.spy(new AsyncConfig());

    @Test
    @DisplayName("종료 중에 금지된 말 실행기가 회원 도메인 실행기로 제출한 작업까지 완료하는 활동 수행")
    void testAsyncExecutorShutdownLifecycle_givenTaskSubmittingToMemberExecutor_willCompleteSubmittedTask()
            throws InterruptedException {
        // given
        ExecutorService prohibitedWordExecutor = Executors.newVirtualThreadPerTaskExecutor();
        ExecutorService memberDomainExecutor = Executors.newVirtualThreadPerTaskExecutor();
        doReturn(prohibitedWordExecutor).when(asyncConfig).prohibitedWordExecutor();
        doReturn(memberDomainExecutor).when(asyncConfig).memberDomainExecutor();
        AsyncExecutorShutdownLifecycle lifecycle =
                asyncConfig.asyncExecutorShutdownLifecycle(new LifecycleProperties());
        CountDownLatch startLatch = new CountDownLatch(1);
        AtomicBoolean isSubmittedTaskCompleted = new AtomicBoolean(false);
        prohibitedWordExecutor.execute(() -> {
            startLatch.countDown();
            while (!prohibitedWordExecutor.isShutdown()) {
                Thread.onSpinWait();
            }
            try {
                // 같은 단계의 실행기가 모두 닫힌 뒤에 제출하도록 기다린다.
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            memberDomainExecutor.execute(() -> isSubmittedTaskCompleted.set(true));
        });
        startLatch.await();

        // when
        lifecycle.stop();

        // then
        assertThat(isSubmittedTaskCompleted).isTrue();
        assertThat(memberDomainExecutor.isTerminated()).isTrue();
    }
}
