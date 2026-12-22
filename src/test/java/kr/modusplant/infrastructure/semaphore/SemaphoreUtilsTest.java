package kr.modusplant.infrastructure.semaphore;

import kr.modusplant.shared.api.jdbc.ThrottledDataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.Mockito;
import org.slf4j.Logger;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.*;

@SuppressWarnings("unchecked")
class SemaphoreUtilsTest {
    private static final long TIMEOUT_MS = 1000L;
    private static final String INTERRUPT_MESSAGE = "인터럽트 발생";
    private static final String TIMEOUT_MESSAGE = "{}ms 초과";
    private static final String ERROR_MESSAGE = "실패 - first = {}, second = {}";

    private final Semaphore semaphore = Mockito.mock(Semaphore.class);
    private final Logger log = Mockito.mock(Logger.class);
    private final Supplier<String> supplier = Mockito.mock(Supplier.class);
    private final Runnable runnable = Mockito.mock(Runnable.class);

    @Test
    @DisplayName("획득한 세마포어로 Optional 반환")
    void testAcquireAndProcess_givenAcquiredSemaphore_willReturnOptional() throws InterruptedException {
        // given
        given(semaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);
        given(supplier.get()).willReturn("result");

        // when
        Optional<String> result = acquireAndProcessSupplier();

        // then
        assertThat(result).contains("result");
        InOrder inOrder = inOrder(supplier, semaphore);
        inOrder.verify(supplier).get();
        inOrder.verify(semaphore).release();
        verifyNoInteractions(log);
    }

    @Test
    @DisplayName("세마포어 획득 시간 초과로 빈 Optional 반환")
    void testAcquireAndProcess_givenTimeout_willReturnEmptyOptional() throws InterruptedException {
        // given
        given(semaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(false);

        // when
        Optional<String> result = acquireAndProcessSupplier();

        // then
        assertThat(result).isEmpty();
        verifyNoInteractions(supplier);
        verify(semaphore, never()).release();
        verify(log).error(TIMEOUT_MESSAGE, TIMEOUT_MS);
    }

    @Test
    @DisplayName("세마포어 대기 중 인터럽트로 빈 Optional 반환")
    void testAcquireAndProcess_givenInterrupt_willReturnEmptyOptional() throws InterruptedException {
        // given
        given(semaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willThrow(new InterruptedException());

        // when
        Optional<String> result = acquireAndProcessSupplier();

        // then
        assertThat(Thread.interrupted()).isTrue();
        assertThat(result).isEmpty();
        verifyNoInteractions(supplier);
        verify(semaphore, never()).release();
        verify(log).error(INTERRUPT_MESSAGE);
    }

    @Test
    @DisplayName("작업 예외로 빈 Optional 반환")
    void testAcquireAndProcess_givenTaskException_willReturnEmptyOptional() throws InterruptedException {
        // given
        RuntimeException exception = new RuntimeException("Fail");
        given(semaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);
        given(supplier.get()).willThrow(exception);

        // when
        Optional<String> result = acquireAndProcessSupplier();

        // then
        assertThat(result).isEmpty();
        verify(semaphore).release();
        verify(log).error(ERROR_MESSAGE, "first", "second", exception);
    }

    @Test
    @DisplayName("반환값 없는 작업으로 활동 수행")
    void testAcquireAndProcess_givenRunnable_willProcessAction() throws InterruptedException {
        // given
        given(semaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);

        // when
        acquireAndProcessRunnable();

        // then
        InOrder inOrder = inOrder(runnable, semaphore);
        inOrder.verify(runnable).run();
        inOrder.verify(semaphore).release();
        verifyNoInteractions(log);
    }

    @Test
    @DisplayName("예외가 발생하는 반환값 없는 작업으로 실패 로그 기록")
    void testAcquireAndProcess_givenRunnableException_willLogError() throws InterruptedException {
        // given
        RuntimeException exception = new RuntimeException("Fail");
        given(semaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);
        willThrow(exception).given(runnable).run();

        // when
        acquireAndProcessRunnable();

        // then
        verify(semaphore).release();
        verify(log).error(ERROR_MESSAGE, "first", "second", exception);
    }

    @Test
    @DisplayName("작업이 동시에 여는 커넥션들로 같은 세마포어에서 활동 수행")
    void testAcquireAndProcess_givenConcurrentConnections_willProcessActionWithSameSemaphore() throws Exception {
        // given
        DataSource dataSource = Mockito.mock(DataSource.class);
        given(dataSource.getConnection()).willAnswer(invocation -> Mockito.mock(Connection.class));
        ThrottledDataSource throttledDataSource = new ThrottledDataSource(dataSource, 1);
        given(semaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);
        given(supplier.get()).willAnswer(invocation -> {
            try (Connection ignoredFirst = throttledDataSource.getConnection();
                 Connection ignoredSecond = throttledDataSource.getConnection()) {
                return "result";
            }
        });

        // when
        Optional<String> result = acquireAndProcessSupplier();

        // then
        assertThat(result).contains("result");
        verify(semaphore, times(2)).tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS);
        verify(semaphore, times(2)).release();
    }

    @Test
    @DisplayName("작업 예외 이후의 커넥션으로 세마포어 활동 미수행")
    void testAcquireAndProcess_givenConnectionAfterTaskException_willNotProcessActionWithSemaphore() throws Exception {
        // given
        DataSource dataSource = Mockito.mock(DataSource.class);
        given(dataSource.getConnection()).willAnswer(invocation -> Mockito.mock(Connection.class));
        ThrottledDataSource throttledDataSource = new ThrottledDataSource(dataSource, 2);
        given(semaphore.tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS)).willReturn(true);
        given(supplier.get()).willThrow(new RuntimeException("Fail"));

        // when
        acquireAndProcessSupplier();

        // then
        try (Connection ignoredFirst = throttledDataSource.getConnection();
             Connection ignoredSecond = throttledDataSource.getConnection()) {
            verify(semaphore, times(1)).tryAcquire(TIMEOUT_MS, TimeUnit.MILLISECONDS);
        }
        verify(semaphore, times(1)).release();
    }

    private Optional<String> acquireAndProcessSupplier() {
        return SemaphoreUtils.acquireAndProcess(semaphore, TIMEOUT_MS, supplier, log,
                INTERRUPT_MESSAGE, TIMEOUT_MESSAGE, ERROR_MESSAGE, "first", "second");
    }

    private void acquireAndProcessRunnable() {
        SemaphoreUtils.acquireAndProcess(semaphore, TIMEOUT_MS, runnable, log,
                INTERRUPT_MESSAGE, TIMEOUT_MESSAGE, ERROR_MESSAGE, "first", "second");
    }
}
