package iwish.server.core.db;

import java.sql.Connection;
import java.util.function.Supplier;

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
