package iwish.server.features.auth.application;

import static org.junit.jupiter.api.Assertions.*;

import iwish.common.auth.LoginRequest;
import iwish.common.auth.RegisterRequest;
import iwish.common.auth.User;
import iwish.common.protocol.ErrorCode;
import iwish.server.core.db.Database;
import iwish.server.core.db.TransactionRunner;
import iwish.server.features.auth.application.AuthService;
import iwish.server.features.auth.data.UserRepository;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AuthServiceTest {

    @TempDir
    Path tempDir;

    private Database database;
    private UserRepository userRepository;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        database = new Database(tempDir.resolve("auth-test-db"));
        database.initialize();
        userRepository = new UserRepository(new TransactionRunner(database));
        authService = new AuthService(userRepository, new PasswordHasher());
    }

    @AfterEach
    void tearDown() {
        if (database != null) {
            database.shutdown();
        }
    }

    @Test
    void register_mixedCaseEmail_storedLowerCasedAndTrimmed() {
        User created = authService.register("  Sara Ali  ", "  Sara.Ali@Example.COM ", "Pass1234");

        assertTrue(created.getId() > 0);
        assertEquals("Sara Ali", created.getFullName());
        assertEquals("sara.ali@example.com", created.getEmail());
        assertTrue(userRepository.existsByEmail("SARA.ALI@EXAMPLE.COM"));
    }

    @Test
    void register_duplicateEmail_throwsEmailTaken() {
        authService.register("User One", "dup@example.com", "Pass1234");

        AuthService.AuthException ex = assertThrows(
                AuthService.AuthException.class,
                () -> authService.register("User Two", "  DUP@EXAMPLE.COM ", "OtherPass1"));
        assertEquals(ErrorCode.EMAIL_TAKEN, ex.getErrorCode());
    }

    @Test
    void register_passwordShorterThanEight_throwsValidationFailed() {
        AuthService.AuthException ex = assertThrows(
                AuthService.AuthException.class,
                () -> authService.register("Short Pass", "short@example.com", "1234567"));
        assertEquals(ErrorCode.VALIDATION_FAILED, ex.getErrorCode());
    }

    @Test
    void register_invalidEmailFormat_throwsValidationFailed() {
        AuthService.AuthException ex = assertThrows(
                AuthService.AuthException.class,
                () -> authService.register("Bad Email", "not-an-email", "Pass1234"));
        assertEquals(ErrorCode.VALIDATION_FAILED, ex.getErrorCode());
    }

    @Test
    void login_wrongEmailAndWrongPassword_returnSameGenericMessage() {
        authService.register("Alice", "alice@example.com", "CorrectPass1");

        AuthService.AuthException unknownEmailEx = assertThrows(
                AuthService.AuthException.class,
                () -> authService.login("nobody@example.com", "CorrectPass1"));
        AuthService.AuthException wrongPasswordEx = assertThrows(
                AuthService.AuthException.class,
                () -> authService.login("alice@example.com", "WrongPass1"));

        assertEquals(ErrorCode.INVALID_CREDENTIALS, unknownEmailEx.getErrorCode());
        assertEquals(ErrorCode.INVALID_CREDENTIALS, wrongPasswordEx.getErrorCode());
        assertEquals(unknownEmailEx.getMessage(), wrongPasswordEx.getMessage());
    }

    @Test
    void login_validCredentials_completesWithinOneSecond() {
        authService.register("Speed User", "speed@example.com", "FastPass123");

        User loggedIn = assertTimeoutPreemptively(
                Duration.ofSeconds(1),
                () -> authService.login("SPEED@EXAMPLE.COM", "FastPass123"));
        assertEquals("speed@example.com", loggedIn.getEmail());
    }

    @Test
    void authModels_serializeAndToString_preserveEqualityAndRedactPasswords() throws Exception {
        User user = new User(42, "Mariam Farouk", "mariam@iwish.com");
        LoginRequest login = new LoginRequest("mariam@iwish.com", "SuperSecret123");
        RegisterRequest register = new RegisterRequest("Mariam Farouk", "mariam@iwish.com", "SuperSecret123");

        assertEquals(user, roundTrip(user));
        assertEquals(login, roundTrip(login));
        assertEquals(register, roundTrip(register));

        assertFalse(login.toString().contains("SuperSecret123"));
        assertFalse(register.toString().contains("SuperSecret123"));
    }

    private static Object roundTrip(Object value) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(value);
        }
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(baos.toByteArray()))) {
            return ois.readObject();
        }
    }
}
