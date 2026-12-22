package kr.modusplant.shared.api.jdbc;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.SQLTransientConnectionException;
import java.util.concurrent.Semaphore;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class ThrottledDataSourceTest {
    private static final int API_CONNECTION_SIZE = 10;
    private static final long BULKHEAD_TIMEOUT_MS = 10L;

    private final DataSource dataSource = Mockito.mock(DataSource.class);
    private final ThrottledDataSource throttledDataSource = new ThrottledDataSource(dataSource, API_CONNECTION_SIZE);
    // 작업의 허가를 뺀 나머지 허가가 1개인 벌크헤드
    private final Semaphore bulkheadSemaphore = new Semaphore(1);

    @AfterEach
    void tearDown() {
        assertThat(getApiSemaphore().availablePermits()).isEqualTo(API_CONNECTION_SIZE);
    }

    @Test
    @DisplayName("벌크헤드 밖에서 API 허가로 Connection 반환")
    void testGetConnection_givenNoBulkhead_willReturnConnection() throws SQLException {
        // given
        given(dataSource.getConnection()).willReturn(Mockito.mock(Connection.class));

        // when
        Connection result = throttledDataSource.getConnection();

        // then
        assertThat(getApiSemaphore().availablePermits()).isEqualTo(API_CONNECTION_SIZE - 1);
        result.close();
    }

    @Test
    @DisplayName("벌크헤드와 소진된 API 허가로 Connection 반환")
    void testGetConnection_givenBulkheadAndExhaustedApiPermits_willReturnConnection() throws SQLException {
        // given
        Connection connection = Mockito.mock(Connection.class);
        given(dataSource.getConnection("username", "password")).willReturn(connection);
        getApiSemaphore().drainPermits();

        // when
        executeWithinBulkhead(() -> {
            Connection result = throttledDataSource.getConnection("username", "password");
            assertThat(bulkheadSemaphore.availablePermits()).isEqualTo(1);
            result.close();
        });

        // then
        verify(connection).close();
        assertThat(getApiSemaphore().availablePermits()).isZero();
        assertThat(bulkheadSemaphore.availablePermits()).isEqualTo(1);
        getApiSemaphore().release(API_CONNECTION_SIZE);
    }

    @Test
    @DisplayName("벌크헤드 안에서 동시에 여는 추가 커넥션으로 Connection 반환")
    void testGetConnection_givenAdditionalConnectionWithinBulkhead_willReturnConnection() throws SQLException {
        // given
        given(dataSource.getConnection()).willReturn(Mockito.mock(Connection.class));

        // when & then
        executeWithinBulkhead(() -> {
            Connection firstConnection = throttledDataSource.getConnection();
            assertThat(bulkheadSemaphore.availablePermits()).isEqualTo(1);

            Connection secondConnection = throttledDataSource.getConnection();
            assertThat(bulkheadSemaphore.availablePermits()).isZero();
            assertThat(getApiSemaphore().availablePermits()).isEqualTo(API_CONNECTION_SIZE);

            secondConnection.close();
            assertThat(bulkheadSemaphore.availablePermits()).isEqualTo(1);
            firstConnection.close();
            assertThat(bulkheadSemaphore.availablePermits()).isEqualTo(1);
        });
    }

    @Test
    @DisplayName("벌크헤드 안에서 차례로 여는 커넥션으로 Connection 반환")
    void testGetConnection_givenSequentialConnectionsWithinBulkhead_willReturnConnection() throws SQLException {
        // given
        given(dataSource.getConnection()).willReturn(Mockito.mock(Connection.class));
        bulkheadSemaphore.drainPermits();

        // when & then
        executeWithinBulkhead(() -> {
            throttledDataSource.getConnection().close();
            assertDoesNotThrow(() -> throttledDataSource.getConnection().close());
        });
        assertThat(bulkheadSemaphore.availablePermits()).isZero();
    }

    @Test
    @DisplayName("벌크헤드 안에서 소진된 벌크헤드 허가로 예외 반환")
    void testGetConnection_givenExhaustedBulkheadPermits_willThrowException() throws SQLException {
        // given
        given(dataSource.getConnection()).willReturn(Mockito.mock(Connection.class));
        bulkheadSemaphore.drainPermits();

        // when & then
        executeWithinBulkhead(() -> {
            Connection firstConnection = throttledDataSource.getConnection();
            assertThatThrownBy(throttledDataSource::getConnection)
                    .isInstanceOf(SQLTransientConnectionException.class);
            firstConnection.close();
        });
        verify(dataSource, times(1)).getConnection();
        assertThat(bulkheadSemaphore.availablePermits()).isZero();
    }

    @Test
    @DisplayName("벌크헤드 안에서 커넥션 획득 실패로 예외 반환")
    void testGetConnection_givenConnectionFailureWithinBulkhead_willThrowException() throws SQLException {
        // given
        given(dataSource.getConnection())
                .willThrow(new SQLException("Fail"))
                .willReturn(Mockito.mock(Connection.class))
                .willThrow(new SQLException("Fail"));

        // when & then
        executeWithinBulkhead(() -> {
            assertThatThrownBy(throttledDataSource::getConnection).isInstanceOf(SQLException.class);
            Connection connection = throttledDataSource.getConnection();
            assertThat(bulkheadSemaphore.availablePermits()).isEqualTo(1);
            assertThatThrownBy(throttledDataSource::getConnection).isInstanceOf(SQLException.class);
            assertThat(bulkheadSemaphore.availablePermits()).isEqualTo(1);
            connection.close();
        });
    }

    @Test
    @DisplayName("인자 없이 PrintWriter 반환")
    void testGetLogWriter_givenNoArgs_willReturnPrintWriter() throws SQLException {
        // given & when
        PrintWriter returnedValue = Mockito.mock(PrintWriter.class);
        given(dataSource.getLogWriter()).willReturn(returnedValue);

        // then
        assertThat(throttledDataSource.getLogWriter()).isEqualTo(returnedValue);
    }

    @Test
    @DisplayName("Writer로 DataSource 위임 활동 수행")
    void testSetLogWriter_givenWriter_willDelegateToDataSource() throws SQLException {
        // given
        PrintWriter mockWriter = Mockito.mock(PrintWriter.class);

        // when
        throttledDataSource.setLogWriter(mockWriter);

        // then
        verify(dataSource).setLogWriter(mockWriter);
    }

    @Test
    @DisplayName("타임아웃으로 DataSource 위임 활동 수행")
    void testSetLoginTimeout_givenTimeout_willDelegateToDataSource() throws SQLException {
        // given
        int timeout = 10;

        // when
        throttledDataSource.setLoginTimeout(timeout);

        // then
        verify(dataSource).setLoginTimeout(timeout);
    }

    @Test
    @DisplayName("인자 없이 int 반환")
    void testGetLoginTimeout_givenNoArgs_willReturnInt() throws SQLException {
        // given & when
        int returnedValue = 10;
        given(dataSource.getLoginTimeout()).willReturn(returnedValue);

        // then
        assertThat(throttledDataSource.getLoginTimeout()).isEqualTo(returnedValue);
    }

    @Test
    @DisplayName("인자 없이 Logger 반환")
    void testGetParentLogger_givenNoArgs_willReturnLogger() throws SQLFeatureNotSupportedException {
        // given & when
        Logger returnedValue = Mockito.mock(Logger.class);
        given(dataSource.getParentLogger()).willReturn(returnedValue);

        // then
        assertThat(throttledDataSource.getParentLogger()).isEqualTo(returnedValue);
    }

    @Test
    @DisplayName("클래스로 Object 반환")
    void testUnwrap_givenClass_willReturnObject() throws SQLException {
        // given & when
        Object returnedValue = Mockito.mock(Object.class);
        given(dataSource.unwrap(any())).willReturn(returnedValue);

        // then
        assertThat(throttledDataSource.unwrap(Object.class)).isEqualTo(returnedValue);
    }

    @Test
    @DisplayName("클래스로 불리언 반환")
    void testIsWrapperFor_givenClass_willReturnBoolean() throws SQLException {
        // given & when
        boolean returnedValue = true;
        given(dataSource.isWrapperFor(any())).willReturn(returnedValue);

        // then
        assertThat(throttledDataSource.isWrapperFor(Object.class)).isEqualTo(returnedValue);
    }

    private Semaphore getApiSemaphore() {
        return (Semaphore) ReflectionTestUtils.getField(throttledDataSource, "semaphore");
    }

    private void executeWithinBulkhead(SqlTask task) {
        BulkheadExecutionContext.executeWithinBulkhead(bulkheadSemaphore, BULKHEAD_TIMEOUT_MS, () -> {
            try {
                task.run();
                return null;
            } catch (SQLException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    @FunctionalInterface
    private interface SqlTask {
        void run() throws SQLException;
    }
}
