package iwish.server.core.db;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** The embedded Derby database. */
public class Database {

    private static final String DERBY_SHUTDOWN_OK = "08006";

    private final String url;

    public Database(String dbDir) {
        this.url = "jdbc:derby:" + dbDir;
    }

    /** Boots Derby, creating the database if it is new. */
    public void open() throws IOException {
        // TODO milestone 1: run db/schema.sql here when the database is new.
        try (Connection connection = DriverManager.getConnection(url + ";create=true")) {
            connection.getMetaData();
        } catch (SQLException e) {
            throw new IOException("Cannot open database: " + e.getMessage(), e);
        }
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url);
    }

    public void close() {
        try {
            DriverManager.getConnection(url + ";shutdown=true").close();
        } catch (SQLException e) {
            // Derby reports a successful shutdown as an exception.
            if (!DERBY_SHUTDOWN_OK.equals(e.getSQLState())) {
                e.printStackTrace();
            }
        }
    }
}
