package kr.modusplant.shared.api.jdbc;

import javax.sql.DataSource;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Optional;
import java.util.concurrent.Semaphore;
import java.util.logging.Logger;

public class ThrottledDataSource implements DataSource {

    private final DataSource delegatedDataSource;
    private final Semaphore semaphore;

    public ThrottledDataSource(DataSource delegatedDataSource, int maxConcurrentConnections) {
        this.delegatedDataSource = delegatedDataSource;
        this.semaphore = new Semaphore(maxConcurrentConnections);
    }

    @Override
    public Connection getConnection() throws SQLException {
        return getThrottledConnection(delegatedDataSource::getConnection);
    }

    @Override
    public Connection getConnection(String username, String password) throws SQLException {
        return getThrottledConnection(() -> delegatedDataSource.getConnection(username, password));
    }

    @Override
    public PrintWriter getLogWriter() throws SQLException {
        return delegatedDataSource.getLogWriter();
    }

    @Override
    public void setLogWriter(PrintWriter out) throws SQLException {
        delegatedDataSource.setLogWriter(out);
    }

    @Override
    public void setLoginTimeout(int seconds) throws SQLException {
        delegatedDataSource.setLoginTimeout(seconds);
    }

    @Override
    public int getLoginTimeout() throws SQLException {
        return delegatedDataSource.getLoginTimeout();
    }

    @Override
    public Logger getParentLogger() throws SQLFeatureNotSupportedException {
        return delegatedDataSource.getParentLogger();
    }

    @Override
    public <T> T unwrap(Class<T> iface) throws SQLException {
        return delegatedDataSource.unwrap(iface);
    }

    @Override
    public boolean isWrapperFor(Class<?> iface) throws SQLException {
        return delegatedDataSource.isWrapperFor(iface);
    }

    private Connection getThrottledConnection(ConnectionSupplier connectionSupplier) throws SQLException {
        boolean isSuccess = false;
        Runnable permitRelease = acquirePermitRelease();

        try {
            ThrottledConnection throttledConnection = new ThrottledConnection(connectionSupplier.get(), permitRelease);
            isSuccess = true;
            return throttledConnection;
        } finally {
            if (!isSuccess) {
                permitRelease.run();
            }
        }
    }

    private Runnable acquirePermitRelease() throws SQLException {
        try {
            Optional<BulkheadExecutionContext> bulkheadExecutionContext = BulkheadExecutionContext.getCurrentContext();
            if (bulkheadExecutionContext.isPresent()) {
                return bulkheadExecutionContext.get().acquireConnectionPermitRelease();
            }
            // 허가를 얻은 뒤 반납 동작을 만들다 실패하면 허가를 반납할 수 없으므로, 반납 동작을 먼저 만든다
            Runnable permitRelease = semaphore::release;
            semaphore.acquire();
            return permitRelease;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Interrupted while waiting for connection: ", e);
        }
    }

    @FunctionalInterface
    private interface ConnectionSupplier {
        Connection get() throws SQLException;
    }
}