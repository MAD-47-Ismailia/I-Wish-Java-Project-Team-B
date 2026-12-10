package iwish.server.core.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;

public final class TransactionRunner {

    private final Database database;

    public TransactionRunner(Database database) {
        this.database = Objects.requireNonNull(database, "database");
    }

   
    public <T> T inTransaction(SqlWork<T> work) {
        Objects.requireNonNull(work, "work");
        try (Connection conn = database.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = work.execute(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException ex) {
                rollbackQuietly(conn, ex);
                if (ex instanceof RuntimeException runtime) {
                    throw runtime;
                }
                throw new IllegalStateException("Transaction failed", ex);
            } finally {
                conn.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to open database connection for transaction", ex);
        }
    }

    public void inTransaction(SqlAction work) {
        Objects.requireNonNull(work, "work");
        inTransaction(conn -> {
            work.execute(conn);
            return null;
        });
    }

    private static void rollbackQuietly(Connection conn, Throwable primary) {
        try {
            conn.rollback();
        } catch (SQLException rollbackEx) {
            primary.addSuppressed(rollbackEx);
        }
    }

 
    @FunctionalInterface
    public interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }

    @FunctionalInterface
    public interface SqlAction {
        void execute(Connection connection) throws SQLException;
    }
}
