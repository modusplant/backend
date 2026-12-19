package kr.modusplant.shared.api.jdbc;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;

import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/**
 * 벌크헤드의 허가를 얻은 작업이 현재 스레드에서 실행되는 동안, 그 작업이 얻는 커넥션마다 같은 벌크헤드의 허가를 배정한다.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class BulkheadExecutionContext {
    private static final ThreadLocal<BulkheadExecutionContext> CURRENT_CONTEXT = new ThreadLocal<>();

    private final Semaphore semaphore;
    private final long timeoutMs;
    private final AtomicBoolean isTaskPermitInUse = new AtomicBoolean(false);

    /**
     * @param semaphore 호출자가 이미 허가 하나를 얻은 세마포어. 그 허가는 호출자가 반납한다
     * @param timeoutMs 작업이 추가로 얻는 커넥션의 허가를 기다리는 최대 시간
     */
    public static <T> T executeWithinBulkhead(Semaphore semaphore, long timeoutMs, Supplier<T> task) {
        CURRENT_CONTEXT.set(new BulkheadExecutionContext(semaphore, timeoutMs));
        try {
            return task.get();
        } finally {
            CURRENT_CONTEXT.remove();
        }
    }

    static Optional<BulkheadExecutionContext> getCurrentContext() {
        return Optional.ofNullable(CURRENT_CONTEXT.get());
    }

    /**
     * 작업의 허가를 쓰는 커넥션이 없으면 그 허가를, 있으면 새로 얻은 허가를 배정한다.
     *
     * @return 배정한 허가를 반납하는 동작
     */
    Runnable acquireConnectionPermitRelease() throws SQLException, InterruptedException {
        // 허가를 얻은 뒤 반납 동작을 만들다 실패하면 허가를 반납할 수 없으므로, 반납 동작을 먼저 만든다
        Runnable taskPermitRelease = () -> isTaskPermitInUse.set(false);
        if (isTaskPermitInUse.compareAndSet(false, true)) {
            return taskPermitRelease;
        }
        Runnable additionalPermitRelease = semaphore::release;
        if (!semaphore.tryAcquire(timeoutMs, TimeUnit.MILLISECONDS)) {
            throw new SQLTransientConnectionException(
                    "Timed out after " + timeoutMs + "ms while waiting for an additional bulkhead permit");
        }
        return additionalPermitRelease;
    }
}
