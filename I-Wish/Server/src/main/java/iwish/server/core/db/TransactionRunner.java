package iwish.server.core.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Coordinates JDBC transactions across services and repositories.
 *
 * <p>Implements Decision D25 (DECISIONS.md): binds the active transaction's {@link Connection}
 * to the current thread via a {@link ThreadLocal} so services never touch {@code java.sql} and
 * nested or cross-service repository calls share the same atomic transaction without deadlocking.
 */
public final class TransactionRunner {

    private final Database database;
    private final ThreadLocal<TransactionState> currentTransaction = new ThreadLocal<>();

    public TransactionRunner(Database database) {
        this.database = Objects.requireNonNull(database, "database");
    }

    /**
     * Runs {@code work} inside a transaction bound to the current thread.
     * Nested calls join the active transaction and mark it rollback-only if they fail.
     */
    public <T> T inTransaction(Supplier<T> work) {
        Objects.requireNonNull(work, "work");
        TransactionState existing = currentTransaction.get();
        if (existing != null) {
            try {
                return work.get();
            } catch (RuntimeException | Error ex) {
                existing.rollbackOnly = true;
                throw ex;
            }
        }

        Connection conn;
        boolean originalAutoCommit;
        try {
            conn = database.openConnection();
            originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
        } catch (SQLException ex) {
            throw new TransactionException("Failed to open database connection for transaction", ex);
        }

        TransactionState state = new TransactionState(conn, originalAutoCommit);
        currentTransaction.set(state);
        try {
            T result = work.get();
            if (state.rollbackOnly) {
                conn.rollback();
            } else {
                conn.commit();
            }
            return result;
        } catch (Throwable primary) {
            rollbackQuietly(conn, primary);
            if (primary instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (primary instanceof Error error) {
                throw error;
            }
            throw new TransactionException("Transaction failed", primary);
        } finally {
            currentTransaction.remove();
            cleanupConnection(conn, originalAutoCommit);
        }
    }

    /**
     * Returns the connection bound to this thread by {@link #inTransaction}. It stays open until
     * the transaction ends, so callers must not close it.
     *
     * @throws IllegalStateException when no transaction is active on this thread
     */
    public Connection currentConnection() {
        TransactionState active = currentTransaction.get();
        if (active == null) {
            throw new IllegalStateException("No active transaction: call this inside tx.inTransaction(...)");
        }
        return active.connection;
    }

    /**
     * Runs void {@code work} inside a transaction bound to the current thread.
     */
    public void inTransaction(Runnable work) {
        Objects.requireNonNull(work, "work");
        inTransaction(() -> {
            work.run();
            return null;
        });
    }

    /**
     * Runs {@code work} against the thread's active transaction connection (without closing it),
     * or opens a short-lived autocommit connection and closes it on completion.
     */
    public <T> T withConnection(SqlWork<T> work) {
        Objects.requireNonNull(work, "work");
        TransactionState active = currentTransaction.get();
        if (active != null) {
            try {
                return work.execute(active.connection);
            } catch (SQLException ex) {
                throw new TransactionException("Database operation failed inside transaction", ex);
            }
        }

        try (Connection conn = database.openConnection()) {
            if (!conn.getAutoCommit()) {
                conn.setAutoCommit(true);
            }
            return work.execute(conn);
        } catch (SQLException ex) {
            throw new TransactionException("Database operation failed", ex);
        }
    }

    /**
     * Runs void {@code work} against the thread's transaction connection or a short-lived autocommit connection.
     */
    public void withConnectionVoid(SqlAction work) {
        Objects.requireNonNull(work, "work");
        withConnection(conn -> {
            work.execute(conn);
            return null;
        });
    }

    /**
     * Package-private inspection helper for tests verifying ThreadLocal cleanup.
     */
    boolean hasActiveTransaction() {
        return currentTransaction.get() != null;
    }

    private static void rollbackQuietly(Connection conn, Throwable primary) {
        try {
            conn.rollback();
        } catch (SQLException rollbackEx) {
            primary.addSuppressed(rollbackEx);
        }
    }

    private static void cleanupConnection(Connection conn, boolean originalAutoCommit) {
        try {
            if (!conn.isClosed() && conn.getAutoCommit() != originalAutoCommit) {
                conn.setAutoCommit(originalAutoCommit);
            }
        } catch (SQLException ignored) {
            // Best-effort restore before closing.
        } finally {
            try {
                conn.close();
            } catch (SQLException ignored) {
                // Best-effort close.
            }
        }
    }

    private static final class TransactionState {
        private final Connection connection;
        private final boolean originalAutoCommit;
        private boolean rollbackOnly;

        private TransactionState(Connection connection, boolean originalAutoCommit) {
            this.connection = connection;
            this.originalAutoCommit = originalAutoCommit;
        }
    }

    /**
     * Repository unit of SQL work returning a value.
     */
    @FunctionalInterface
    public interface SqlWork<T> {
        T execute(Connection connection) throws SQLException;
    }

    /**
     * Repository unit of SQL work without a return value.
     */
    @FunctionalInterface
    public interface SqlAction {
        void execute(Connection connection) throws SQLException;
    }

    /**
     * Unchecked exception wrapping checked {@link SQLException} failures from database operations.
     */
    public static class TransactionException extends IllegalStateException {
        public TransactionException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
