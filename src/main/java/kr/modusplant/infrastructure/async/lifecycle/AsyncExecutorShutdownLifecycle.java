package kr.modusplant.infrastructure.async.lifecycle;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.context.WebServerGracefulShutdownLifecycle;
import org.springframework.context.SmartLifecycle;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
public class AsyncExecutorShutdownLifecycle implements SmartLifecycle {

    public static final int ASYNC_EXECUTOR_PHASE = WebServerGracefulShutdownLifecycle.SMART_LIFECYCLE_PHASE - 2048;

    private final Map<String, ExecutorService> executors;
    private final Duration terminationTimeout;
    private volatile boolean running;

    public AsyncExecutorShutdownLifecycle(Map<String, ExecutorService> executors, Duration terminationTimeout) {
        this.executors = executors;
        this.terminationTimeout = terminationTimeout;
    }

    @Override
    public void start() {
        running = true;
    }

    @Override
    public void stop() {
        executors.values().forEach(ExecutorService::shutdown);
        long deadline = System.nanoTime() + terminationTimeout.toNanos();
        executors.forEach((name, executor) -> awaitTermination(name, executor, deadline));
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
