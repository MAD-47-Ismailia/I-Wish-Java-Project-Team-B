package iwish.server.core.db;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TransactionRunnerTest {

    private Database database;
    private TransactionRunner runner;
    private ParentRepository parentRepo;
    private ChildRepository childRepo;

    @BeforeEach
    void setUp() {
        database = Database.inMemory("tx-test-" + UUID.randomUUID());
        database.initialize();
        runner = new TransactionRunner(database);
        parentRepo = new ParentRepository(runner);
        childRepo = new ChildRepository(runner);

        runner.withConnectionVoid(conn -> {
            try (Statement st = conn.createStatement()) {
                st.execute("CREATE TABLE TEST_PARENTS ("
                        + "ID INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY, "
                        + "NAME VARCHAR(100) NOT NULL)");
                st.execute("CREATE TABLE TEST_CHILDREN ("
                        + "ID INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY, "
                        + "PARENT_ID INTEGER NOT NULL REFERENCES TEST_PARENTS(ID), "
                        + "LABEL VARCHAR(100) NOT NULL)");
            }
        });
    }

    @AfterEach
    void tearDown() {
        if (database != null) {
            database.shutdown();
        }
    }

    @Test
    void inTransaction_success_commitsAllWrites() {
        int parentId = runner.inTransaction(() -> {
            int pId = parentRepo.insert("parent-1");
            childRepo.insert(pId, "child-1");
            return pId;
        });

        assertEquals(1, parentRepo.countAll());
        assertEquals(1, childRepo.countByParentId(parentId));
    }

    @Test
    void inTransaction_exceptionAfterSecondRepositoryWrite_rollsBackBothWrites() {
        assertThrows(IllegalStateException.class, () -> runner.inTransaction(() -> {
            int pId = parentRepo.insert("rolled-back-parent");
            childRepo.insert(pId, "rolled-back-child");
            throw new IllegalStateException("simulated failure after second repo write");
        }));

        assertEquals(0, parentRepo.countAll());
        assertEquals(0, childRepo.countAll());
    }

    @Test
    void inTransaction_nested_joinsOuterConnection() {
        AtomicReference<Connection> outerConn = new AtomicReference<>();
        AtomicReference<Connection> innerConn = new AtomicReference<>();

        assertThrows(RuntimeException.class, () -> runner.inTransaction(() -> {
            outerConn.set(runner.withConnection(c -> c));
            int pId = parentRepo.insert("outer");
            runner.inTransaction(() -> {
                innerConn.set(runner.withConnection(c -> c));
                childRepo.insert(pId, "inner");
            });
            // Throw after inner returns; if inner had committed separately, child/parent would persist.
            throw new RuntimeException("outer abort proves inner did not commit");
        }));

        assertNotNull(outerConn.get());
        assertSame(outerConn.get(), innerConn.get());
        assertEquals(0, parentRepo.countAll());
        assertEquals(0, childRepo.countAll());
    }

    @Test
    void inTransaction_nestedFailureCaughtByOuter_stillRollsBack() {
        runner.inTransaction(() -> {
            parentRepo.insert("outer-before-catch");
            try {
                runner.inTransaction(() -> {
                    int p2 = parentRepo.insert("inner-fail");
                    childRepo.insert(p2, "inner-child");
                    throw new IllegalStateException("inner boom");
                });
            } catch (IllegalStateException ignored) {
                // Outer catches nested exception; rollback-only flag must still roll back everything.
            }
        });

        assertEquals(0, parentRepo.countAll());
        assertEquals(0, childRepo.countAll());
    }

    @Test
    void withConnection_insideTransaction_usesSameConnectionAndDoesNotCloseIt() {
        runner.inTransaction(() -> {
            Connection first = runner.withConnection(c -> c);
            Connection second = runner.withConnection(c -> c);

            assertSame(first, second);
            assertDoesNotThrow(() -> {
                assertFalse(first.isClosed());
                assertFalse(first.getAutoCommit());
            });
        });
    }

    @Test
    void withConnection_outsideTransaction_opensAndClosesAutocommitConnection() throws SQLException {
        Connection first = runner.withConnection(conn -> {
            assertTrue(conn.getAutoCommit());
            assertFalse(conn.isClosed());
            return conn;
        });
        Connection second = runner.withConnection(conn -> conn);

        assertTrue(first.isClosed());
        assertTrue(second.isClosed());
        assertNotSame(first, second);
    }

    @Test
    void inTransaction_afterCompletion_threadLocalIsCleared() {
        runner.inTransaction(() -> parentRepo.insert("ok"));
        assertFalse(runner.hasActiveTransaction());

        assertThrows(RuntimeException.class, () -> runner.inTransaction(() -> {
            parentRepo.insert("fail");
            throw new RuntimeException("boom");
        }));
        assertFalse(runner.hasActiveTransaction());
    }

    @Test
    void inTransaction_twoThreads_useDifferentConnections() throws Exception {
        CountDownLatch bothInside = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Connection> f1 = pool.submit(() -> runner.inTransaction(() -> {
                Connection c = runner.withConnection(conn -> conn);
                bothInside.countDown();
                awaitQuietly(release);
                return c;
            }));
            Future<Connection> f2 = pool.submit(() -> runner.inTransaction(() -> {
                Connection c = runner.withConnection(conn -> conn);
                bothInside.countDown();
                awaitQuietly(release);
                return c;
            }));

            assertTrue(bothInside.await(5, TimeUnit.SECONDS));
            release.countDown();

            Connection c1 = f1.get(5, TimeUnit.SECONDS);
            Connection c2 = f2.get(5, TimeUnit.SECONDS);
            assertNotSame(c1, c2);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void inTransaction_secondRepositoryReadsUncommittedRowOfFirst_noDeadlock() {
        int parentId = assertTimeoutPreemptively(Duration.ofSeconds(3), () ->
                runner.inTransaction(() -> {
                    int pId = parentRepo.insert("uncommitted-parent");
                    assertTrue(parentRepo.existsById(pId));
                    childRepo.insert(pId, "fk-child-of-uncommitted-parent");
                    return pId;
                }));

        assertEquals(1, parentRepo.countAll());
        assertEquals(1, childRepo.countByParentId(parentId));
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Timed out waiting for peer thread");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }

    private static final class ParentRepository {
        private final TransactionRunner runner;

        private ParentRepository(TransactionRunner runner) {
            this.runner = runner;
        }

        int insert(String name) {
            return runner.withConnection(conn -> {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO TEST_PARENTS (NAME) VALUES (?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, name);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        return keys.getInt(1);
                    }
                }
            });
        }

        boolean existsById(int id) {
            return runner.withConnection(conn -> {
                try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM TEST_PARENTS WHERE ID = ?")) {
                    ps.setInt(1, id);
                    try (ResultSet rs = ps.executeQuery()) {
                        return rs.next();
                    }
                }
            });
        }

        int countAll() {
            return runner.withConnection(conn -> {
                try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM TEST_PARENTS");
                     ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getInt(1);
                }
            });
        }
    }

    private static final class ChildRepository {
        private final TransactionRunner runner;

        private ChildRepository(TransactionRunner runner) {
            this.runner = runner;
        }

        void insert(int parentId, String label) {
            runner.withConnectionVoid(conn -> {
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO TEST_CHILDREN (PARENT_ID, LABEL) VALUES (?, ?)")) {
                    ps.setInt(1, parentId);
                    ps.setString(2, label);
                    ps.executeUpdate();
                }
            });
        }

        int countByParentId(int parentId) {
            return runner.withConnection(conn -> {
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT COUNT(*) FROM TEST_CHILDREN WHERE PARENT_ID = ?")) {
                    ps.setInt(1, parentId);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        return rs.getInt(1);
                    }
                }
            });
        }

        int countAll() {
            return runner.withConnection(conn -> {
                try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM TEST_CHILDREN");
                     ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    return rs.getInt(1);
                }
            });
        }
    }
}
