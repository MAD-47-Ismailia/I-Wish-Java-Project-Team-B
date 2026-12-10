package iwish.server.core.db;

import static org.junit.jupiter.api.Assertions.*;

import iwish.common.auth.User;
import iwish.server.features.auth.application.PasswordHasher;
import iwish.server.features.auth.data.UserRepository;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DatabaseTest {

    @TempDir
    Path tempDir;

    @Test
    void initialize_secondDatabaseOpen_preservesInsertedUserAndSeedData() {
        Path dbPath = tempDir.resolve("persist-db");
        Database first = new Database(dbPath);
        first.initialize();

        UserRepository firstRepo = new UserRepository(new TransactionRunner(first));
        assertTrue(firstRepo.existsByEmail("mariam@iwish.com"));
        User inserted = firstRepo.insert(
                "Persisted User",
                "persisted@example.com",
                new PasswordHasher().hash("Pass1234"));
        first.shutdown();

        Database second = new Database(dbPath);
        second.initialize();
        try {
            UserRepository secondRepo = new UserRepository(new TransactionRunner(second));
            assertTrue(secondRepo.existsByEmail("mariam@iwish.com"));
            User loaded = secondRepo.findById(inserted.getId()).orElseThrow();
            assertEquals("persisted@example.com", loaded.getEmail());
            assertEquals("Persisted User", loaded.getFullName());
        } finally {
            second.shutdown();
        }
    }

    @Test
    void usersTable_upperCaseEmailDirectInsert_rejectedByCheckConstraint() throws SQLException {
        Path dbPath = tempDir.resolve("constraint-db");
        Database db = new Database(dbPath);
        db.initialize();
        try (Connection conn = db.openConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO users (username, email, password_hash, full_name) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, "upper_user");
            ps.setString(2, "UPPER@EXAMPLE.COM");
            ps.setString(3, "pbkdf2-sha256:120000:c2FsdA==:aGFzaA==");
            ps.setString(4, "Upper User");
            assertThrows(SQLException.class, ps::executeUpdate);
        } finally {
            db.shutdown();
        }
    }
}
