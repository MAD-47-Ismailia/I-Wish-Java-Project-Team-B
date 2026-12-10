package iwish.server.core.db;

import java.sql.Connection;
import java.util.function.Supplier;

/**
 * Supplier<Connection> for every Jdbc repository: returns the connection of the
 * current transaction (D25). Repositories must be called inside tx.inTransaction(...).
 */
public class TransactionConnection implements Supplier<Connection> {
    private final TransactionRunner tx;

    public TransactionConnection(TransactionRunner tx) {
        this.tx = tx;
    }

    @Override
    public Connection get() {
        return tx.currentConnection();
    }
}
