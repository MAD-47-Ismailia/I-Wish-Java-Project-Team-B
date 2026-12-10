package iwish.server.core.db;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.sql.Connection;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TransactionConnectionTest {

    private Database database;
    private TransactionRunner tx;
    private TransactionConnection connections;

    @BeforeEach
    void setUp() {
        database = Database.inMemory("tx-connection-test-" + UUID.randomUUID());
        database.initialize();
        tx = new TransactionRunner(database);
        connections = new TransactionConnection(tx);
    }

    @AfterEach
    void tearDown() {
        database.shutdown();
    }

    @Test
    void insideTransaction_everyGetReturnsTheTransactionConnection() {
        assertTrue(tx.inTransaction(new SameConnectionCheck()));
    }

    @Test
    void outsideTransaction_throws() {
        try {
            connections.get();
            fail("expected an error outside tx.inTransaction(...)");
        } catch (IllegalStateException expected) {
            // repositories must be used inside a transaction
        }
    }

    private class SameConnectionCheck implements Supplier<Boolean> {
        @Override
        public Boolean get() {
            Connection first = connections.get();
            Connection second = connections.get();
            assertSame(first, second);
            assertSame(tx.currentConnection(), first);
            return Boolean.TRUE;
        }
    }
}
