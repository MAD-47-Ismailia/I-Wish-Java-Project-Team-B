package iwish.server.features.auth.application;

import static org.junit.jupiter.api.Assertions.*;

import iwish.common.auth.AvatarRules;
import iwish.common.auth.LoginRequest;
import iwish.common.auth.RegisterRequest;
import iwish.common.auth.UpdateProfileRequest;
import iwish.common.auth.User;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.ServerConfig;
import iwish.server.core.db.Database;
import iwish.server.core.db.TransactionRunner;
import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.SessionRegistry;
import iwish.server.features.auth.data.UserRepository;
import iwish.server.features.auth.handler.GetProfileHandler;
import iwish.server.features.auth.handler.UpdateProfileHandler;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputFilter;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import javax.imageio.ImageIO;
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
        TransactionRunner runner = new TransactionRunner(database);
        userRepository = new UserRepository(runner);
        authService = new AuthService(userRepository, new PasswordHasher(), runner);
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

    @Test
    void register_validAvatarAndBirthDate_loginReturnsSavedValues() throws Exception {
        byte[] png = samplePngBytes(96, 96, Color.PINK);
        LocalDate birthDate = LocalDate.of(2003, 2, 26);

        User created = authService.register("Maya Lin", "maya.profile@example.com", "Pass1234", png, birthDate);
        assertArrayEquals(png, created.getAvatar());
        assertEquals(birthDate, created.getBirthDate());

        User loggedIn = authService.login("maya.profile@example.com", "Pass1234");
        assertArrayEquals(png, loggedIn.getAvatar());
        assertEquals(birthDate, loggedIn.getBirthDate());
    }

    @Test
    void register_oversizedOrInvalidAvatarOrFutureBirthDate_rejectedWithValidationFailed() {
        byte[] oversized = new byte[AvatarRules.MAX_BYTES + 1];
        AuthService.AuthException sizeEx = assertThrows(AuthService.AuthException.class,
                () -> authService.register("User", "size@example.com", "Pass1234", oversized, null));
        assertEquals(ErrorCode.VALIDATION_FAILED, sizeEx.getErrorCode());

        byte[] notImage = "not a png image".getBytes(StandardCharsets.UTF_8);
        AuthService.AuthException formatEx = assertThrows(AuthService.AuthException.class,
                () -> authService.register("User", "fmt@example.com", "Pass1234", notImage, null));
        assertEquals(ErrorCode.VALIDATION_FAILED, formatEx.getErrorCode());

        AuthService.AuthException futureEx = assertThrows(AuthService.AuthException.class,
                () -> authService.register("User", "future@example.com", "Pass1234", null, LocalDate.now().plusDays(1)));
        assertEquals(ErrorCode.VALIDATION_FAILED, futureEx.getErrorCode());
    }

    @Test
    void updateProfile_avatarAndOneTimeBirthDate_persistsAndRejectsSecondBirthDate() throws Exception {
        User created = authService.register("Tariq", "tariq@example.com", "Pass1234");
        byte[] avatar1 = samplePngBytes(80, 80, Color.MAGENTA);

        User updatedAvatar = authService.updateProfile(
                created.getId(), new UpdateProfileRequest(avatar1, false, null));
        assertArrayEquals(avatar1, updatedAvatar.getAvatar());
        assertArrayEquals(avatar1, authService.getProfile(created.getId()).getAvatar());

        User removedAvatar = authService.updateProfile(
                created.getId(), new UpdateProfileRequest(null, true, null));
        assertNull(removedAvatar.getAvatar());
        assertFalse(removedAvatar.hasAvatar());

        LocalDate birthDate = LocalDate.of(1999, 5, 14);
        User setBirth = authService.updateProfile(
                created.getId(), new UpdateProfileRequest(null, false, birthDate));
        assertEquals(birthDate, setBirth.getBirthDate());

        AuthService.AuthException lockedEx = assertThrows(AuthService.AuthException.class,
                () -> authService.updateProfile(created.getId(),
                        new UpdateProfileRequest(null, false, LocalDate.of(2000, 1, 1))));
        assertEquals(ErrorCode.VALIDATION_FAILED, lockedEx.getErrorCode());
        assertEquals(birthDate, authService.getProfile(created.getId()).getBirthDate());
    }

    @Test
    void profileHandlers_noSessionReturnsNotAuthenticatedAndSessionUserIdWins() {
        User userA = authService.register("User A", "a@example.com", "Pass1234");
        User userB = authService.register("User B", "b@example.com", "Pass1234");

        GetProfileHandler getHandler = new GetProfileHandler(authService);
        UpdateProfileHandler updateHandler = new UpdateProfileHandler(authService);

        Response noSessionGet = getHandler.handle(Request.of(MessageType.AUTH_PROFILE_GET), null);
        assertEquals(ErrorCode.NOT_AUTHENTICATED, noSessionGet.getError());

        ClientHandler sessionA = new ClientHandler(
                1L, new Socket(), new RequestDispatcher(), new SessionRegistry(),
                h -> {}, msg -> {}, () -> {});
        sessionA.setAuthenticatedUser(userA.getId(), userA.getFullName());

        LocalDate dateA = LocalDate.of(2001, 4, 10);
        Response updateRes = updateHandler.handle(
                Request.of(MessageType.AUTH_PROFILE_UPDATE, new UpdateProfileRequest(null, false, dateA)),
                sessionA);
        assertTrue(updateRes.isSuccess());
        assertEquals(userA.getId(), ((User) updateRes.getPayload()).getId());
        assertEquals(dateA, authService.getProfile(userA.getId()).getBirthDate());
        assertNull(authService.getProfile(userB.getId()).getBirthDate());
    }

    @Test
    void objectInputFilter_registerAndProfileRequestsWithAvatarAndDate_accepted() throws Exception {
        byte[] png = samplePngBytes(64, 64, Color.CYAN);
        LocalDate date = LocalDate.of(2002, 8, 19);

        Request registerReq = Request.of(MessageType.AUTH_REGISTER,
                new RegisterRequest("Maya", "filter@example.com", "Pass1234", png, date));
        Request updateReq = Request.of(MessageType.AUTH_PROFILE_UPDATE,
                new UpdateProfileRequest(png, false, date));

        assertEquals(registerReq, roundTripWithFilter(registerReq));
        assertEquals(updateReq, roundTripWithFilter(updateReq));
    }

    private static byte[] samplePngBytes(int w, int h, Color color) throws Exception {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, "png", baos);
        return baos.toByteArray();
    }

    private static Object roundTripWithFilter(Object value) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(value);
        }
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(baos.toByteArray()))) {
            ois.setObjectInputFilter(ObjectInputFilter.Config.createFilter(ServerConfig.OBJECT_INPUT_FILTER));
            return ois.readObject();
        }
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
