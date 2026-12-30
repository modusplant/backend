package kr.modusplant.infrastructure.async.lifecycle;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.context.WebServerGracefulShutdownLifecycle;
import org.springframework.context.SmartLifecycle;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
public class AsyncExecutorShutdownLifecycle implements SmartLifecycle {

    public static final int ASYNC_EXECUTOR_PHASE = WebServerGracefulShutdownLifecycle.SMART_LIFECYCLE_PHASE - 2048;

    private final List<Map<String, ExecutorService>> executorStages;
    private final Duration terminationTimeout;
    private volatile boolean running;

    public AsyncExecutorShutdownLifecycle(List<Map<String, ExecutorService>> executorStages, Duration terminationTimeout) {
        this.executorStages = executorStages;
        this.terminationTimeout = terminationTimeout;
    }

    @Override
    public void start() {
        running = true;
    }

    @Override
    public void stop() {
        long deadline = System.nanoTime() + terminationTimeout.toNanos();
        int remainingStageCount = executorStages.size();
        for (Map<String, ExecutorService> executors : executorStages) {
            // 앞 단계가 지연되어도 뒤 단계의 대기 시간이 남도록, 남은 시간을 남은 단계 수로 나누어 할당한다.
            long stageStartTime = System.nanoTime();
            long stageDeadline = stageStartTime + (deadline - stageStartTime) / remainingStageCount;
            executors.values().forEach(ExecutorService::shutdown);
            executors.forEach((name, executor) -> awaitTermination(name, executor, stageDeadline));
            remainingStageCount--;
        }
        running = false;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public int getPhase() {
        return ASYNC_EXECUTOR_PHASE;
    }

    private void awaitTermination(String name, ExecutorService executor, long deadline) {
        try {
            if (!executor.awaitTermination(Math.max(0, deadline - System.nanoTime()), TimeUnit.NANOSECONDS)) {
                log.warn("[Async] 종료 대기 시간 초과로 실행 중인 작업 강제 중단 - executor = {}", name);
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }
    }
}
