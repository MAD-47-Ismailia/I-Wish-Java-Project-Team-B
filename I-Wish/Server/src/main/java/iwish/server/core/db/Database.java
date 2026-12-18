package iwish.server.core.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class Database {
    private static final String SCHEMA_RESOURCE = "/db/schema.sql";
    private static final String SEED_RESOURCE = "/db/seed.sql";

    private final Path databasePath;
    private final String jdbcUrl;
    private final boolean inMemory;

    public Database(Path databasePath) {
        this.databasePath = Objects.requireNonNull(databasePath, "databasePath").toAbsolutePath().normalize();
        this.jdbcUrl = "jdbc:derby:" + this.databasePath.toString().replace('\\', '/');
        this.inMemory = false;
    }

    private Database(String jdbcUrl, boolean inMemory) {
        this.databasePath = null;
        this.jdbcUrl = Objects.requireNonNull(jdbcUrl, "jdbcUrl");
        this.inMemory = inMemory;
    }

    public static Database inMemory(String name) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("In-memory database name must not be blank");
        }
        return new Database("jdbc:derby:memory:" + name, true);
    }

    public synchronized void initialize() {
        try (Connection conn = DriverManager.getConnection(jdbcUrl + ";create=true")) {
            if (!hasUsersTable(conn)) {
                boolean originalAutoCommit = conn.getAutoCommit();
                conn.setAutoCommit(false);
                try {
                    runSqlScript(conn, SCHEMA_RESOURCE);
                    runSqlScript(conn, SEED_RESOURCE);
                    conn.commit();
                } catch (SQLException | RuntimeException ex) {
                    conn.rollback();
                    throw ex;
                } finally {
                    conn.setAutoCommit(originalAutoCommit);
                }
            }
            migrateUsersColumns(conn);
            migrateNotificationTypes(conn);
        } catch (SQLException ex) {
            throw new IllegalStateException("Failed to initialize Derby database at " + jdbcUrl, ex);
        }
    }

    Connection openConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl);
    }

    public synchronized void shutdown() {
        String suffix = inMemory ? ";drop=true" : ";shutdown=true";
        try {
            DriverManager.getConnection(jdbcUrl + suffix);
        } catch (SQLException ex) {
            if (!"08006".equals(ex.getSQLState()) && !"XJ015".equals(ex.getSQLState())) {
                throw new IllegalStateException("Failed to shut down Derby database", ex);
            }
        }
    }

    public Path getDatabasePath() {
        return databasePath;
    }

    private static boolean hasUsersTable(Connection conn) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet rs = meta.getTables(null, null, "USERS", new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private static void migrateUsersColumns(Connection conn) throws SQLException {
        DatabaseMetaData meta = conn.getMetaData();
        if (!hasColumn(meta, "USERS", "AVATAR")) {
            try (Statement st = conn.createStatement()) {
                st.execute("ALTER TABLE USERS ADD COLUMN AVATAR BLOB(65536)");
            }
        }
        if (!hasColumn(meta, "USERS", "BIRTH_DATE")) {
            try (Statement st = conn.createStatement()) {
                st.execute("ALTER TABLE USERS ADD COLUMN BIRTH_DATE DATE");
            }
        }
        if (!hasColumn(meta, "USERS", "ROLE")) {
            try (Statement st = conn.createStatement()) {
                st.execute("ALTER TABLE USERS ADD COLUMN ROLE VARCHAR(10) NOT NULL DEFAULT 'USER'");
            }
        }
    }

    /** Databases created before CONTRIBUTION_ADDED existed still have the old CHECK constraints. */
    private static void migrateNotificationTypes(Connection conn) throws SQLException {
        try (ResultSet table = conn.getMetaData().getTables(null, null, "NOTIFICATIONS", new String[]{"TABLE"})) {
            if (!table.next()) {
                return;
            }
        }
        String typeCheck = checkDefinition(conn, "CK_NOTIF_TYPE");
        if (typeCheck != null && typeCheck.contains("CONTRIBUTION_ADDED")) {
            return;
        }
        boolean originalAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try (Statement st = conn.createStatement()) {
            if (typeCheck != null) {
                st.execute("ALTER TABLE NOTIFICATIONS DROP CONSTRAINT CK_NOTIF_TYPE");
            }
            if (checkDefinition(conn, "CK_NOTIF_REF") != null) {
                st.execute("ALTER TABLE NOTIFICATIONS DROP CONSTRAINT CK_NOTIF_REF");
            }
            st.execute("ALTER TABLE NOTIFICATIONS ADD CONSTRAINT CK_NOTIF_TYPE CHECK (TYPE IN ('FRIEND_REQUEST', "
                    + "'FRIEND_ACCEPTED', 'GIFT_COMPLETED', 'GIFT_RECEIVED', 'CONTRIBUTION_REFUNDED', 'CONTRIBUTION_ADDED'))");
            st.execute("ALTER TABLE NOTIFICATIONS ADD CONSTRAINT CK_NOTIF_REF CHECK ("
                    + "(TYPE IN ('FRIEND_REQUEST', 'FRIEND_ACCEPTED') AND FRIENDSHIP_ID IS NOT NULL AND COMPLETION_ID IS NULL) "
                    + "OR (TYPE IN ('GIFT_COMPLETED', 'GIFT_RECEIVED') AND FRIENDSHIP_ID IS NULL) "
                    + "OR (TYPE IN ('CONTRIBUTION_REFUNDED', 'CONTRIBUTION_ADDED') AND FRIENDSHIP_ID IS NULL AND COMPLETION_ID IS NULL))");
            conn.commit();
        } catch (SQLException ex) {
            conn.rollback();
            throw ex;
        } finally {
            conn.setAutoCommit(originalAutoCommit);
        }
    }

    private static String checkDefinition(Connection conn, String constraintName) throws SQLException {
        String sql = "SELECT CAST(c.CHECKDEFINITION AS VARCHAR(2000)) FROM SYS.SYSCHECKS c "
                + "JOIN SYS.SYSCONSTRAINTS k ON k.CONSTRAINTID = c.CONSTRAINTID WHERE k.CONSTRAINTNAME = ?";
        try (java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, constraintName);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static boolean hasColumn(DatabaseMetaData meta, String tableName, String columnName) throws SQLException {
        try (ResultSet rs = meta.getColumns(null, null, tableName, columnName)) {
            return rs.next();
        }
    }

    private static void runSqlScript(Connection conn, String resourcePath) throws SQLException {
        String script = readResource(resourcePath);
        for (String sql : parseStatements(script)) {
            try (Statement statement = conn.createStatement()) {
                statement.execute(sql);
            }
        }
    }

    private static String readResource(String resourcePath) {
        try (InputStream in = Database.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IllegalStateException("Missing SQL resource on classpath: " + resourcePath);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read SQL resource: " + resourcePath, ex);
        }
    }

    static List<String> parseStatements(String script) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        int len = script.length();
        for (int i = 0; i < len; i++) {
            char ch = script.charAt(i);
            if (!inSingleQuote && ch == '-' && i + 1 < len && script.charAt(i + 1) == '-') {
                while (i < len && script.charAt(i) != '\n') {
                    i++;
                }
                current.append('\n');
                continue;
            }
            if (ch == '\'') {
                inSingleQuote = !inSingleQuote;
                current.append(ch);
            } else if (!inSingleQuote && ch == ';') {
                String trimmed = current.toString().trim();
                if (!trimmed.isEmpty()) {
                    statements.add(trimmed);
                }
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }
        String tail = current.toString().trim();
        if (!tail.isEmpty()) {
            statements.add(tail);
        }
        return statements;
    }
}
