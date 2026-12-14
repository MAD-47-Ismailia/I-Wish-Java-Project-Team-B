package iwish.server.core.db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public final class TransactionRunner {
    private final Database database;
    private final ThreadLocal<TransactionState> currentTransaction = new ThreadLocal<>();

    public TransactionRunner(Database database) {
        this.database = Objects.requireNonNull(database, "database");
    }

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
                runAfterCommit(state);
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

    public void afterCommit(Runnable action) {
        Objects.requireNonNull(action, "action");
        TransactionState active = currentTransaction.get();
        if (active == null) {
            action.run();
            return;
        }
        active.afterCommit.add(action);
    }

    public Connection currentConnection() {
        TransactionState active = currentTransaction.get();
        if (active == null) {
            throw new IllegalStateException("No active transaction: call this inside tx.inTransaction(...)");
        }
        return active.connection;
    }

    public void inTransaction(Runnable work) {
        Objects.requireNonNull(work, "work");
        inTransaction(() -> {
            work.run();
            return null;
        });
    }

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

    public void withConnectionVoid(SqlAction work) {
        Objects.requireNonNull(work, "work");
        withConnection(conn -> {
            work.execute(conn);
            return null;
        });
    }

    boolean hasActiveTransaction() {
        return currentTransaction.get() != null;
    }

    private static void runAfterCommit(TransactionState state) {
        for (Runnable action : state.afterCommit) {
            try {
                action.run();
            } catch (RuntimeException ignored) {
            }
        }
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
        } finally {
            try {
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }

    private static final class TransactionState {
        private final Connection connection;
        private final boolean originalAutoCommit;
        private boolean rollbackOnly;
        private final List<Runnable> afterCommit = new ArrayList<>();

        private TransactionState(Connection connection, boolean originalAutoCommit) {
            this.connection = connection;
            this.originalAutoCommit = originalAutoCommit;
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

    public static class TransactionException extends IllegalStateException {
        public TransactionException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
