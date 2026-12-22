package kr.modusplant.infrastructure.semaphore;

import kr.modusplant.shared.api.jdbc.BulkheadExecutionContext;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.slf4j.Logger;

import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class SemaphoreUtils {

    public static void acquireAndProcess(Semaphore semaphore, long timeoutMs, Runnable task, Logger log,
                                         String interruptMsg, String timeoutMsg, String errorMsg, Object... args) {
        Supplier<Void> supplier = () -> {
            task.run();
            return null;
        };
        acquireAndProcess(semaphore, timeoutMs, supplier, log, interruptMsg, timeoutMsg, errorMsg, args);
    }

    /**
     * @param timeoutMsg {@code timeoutMs}를 유일한 인자로 받는 로그 메시지
     * @return 작업의 결과. 세마포어를 획득하지 못하거나 작업에서 예외가 발생하면 빈 값
     */
    public static <T> Optional<T> acquireAndProcess(Semaphore semaphore, long timeoutMs, Supplier<T> task, Logger log,
                                                    String interruptMsg, String timeoutMsg, String errorMsg, Object... args) {
        boolean acquired;
        try {
            acquired = semaphore.tryAcquire(timeoutMs, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error(interruptMsg);
            return Optional.empty();
        }

        if (!acquired) {
            log.error(timeoutMsg, timeoutMs);
            return Optional.empty();
        }

        try {
            return Optional.ofNullable(BulkheadExecutionContext.executeWithinBulkhead(semaphore, timeoutMs, task));
        } catch (Exception e) {
            Object[] newArgs = Arrays.copyOf(args, args.length + 1);
            newArgs[args.length] = e;
            log.error(errorMsg, newArgs);
            return Optional.empty();
        } finally {
            semaphore.release();
        }
    }
}
