package iwish.client.features.auth.application;

import static org.junit.jupiter.api.Assertions.*;

import iwish.client.core.SessionHolder;
import iwish.client.core.network.ServerTransport;
import iwish.client.core.network.ServiceException;
import iwish.common.auth.LoginRequest;
import iwish.common.auth.RegisterRequest;
import iwish.common.auth.UpdateProfileRequest;
import iwish.common.auth.User;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import java.time.LocalDate;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

class AuthServiceTest {

    @Test
    void register_validInput_trimsNameLowerCasesEmailAndReturnsUser() {
        FakeTransport transport = new FakeTransport(req -> {
            assertEquals(MessageType.AUTH_REGISTER, req.getType());
            RegisterRequest payload = (RegisterRequest) req.getPayload();
            assertEquals("Maya Lin", payload.getFullName());
            assertEquals("maya.lin@iwish.com", payload.getEmail());
            return Response.ok(req.getType(), req.getRequestId(),
                    new User(10, payload.getFullName(), payload.getEmail()));
        });

        AuthService service = new AuthService(transport, new SessionHolder());
        User user = service.register("  Maya Lin ", "  MAYA.LIN@IWish.com ", "Pass1234");

        assertEquals(10, user.getId());
        assertEquals("maya.lin@iwish.com", user.getEmail());
    }

    @Test
    void register_emailTaken_throwsServiceExceptionWithFriendlyMessage() {
        FakeTransport transport = new FakeTransport(req -> Response.error(
                req.getType(), req.getRequestId(), ErrorCode.EMAIL_TAKEN, "Already exists"));

        AuthService service = new AuthService(transport, new SessionHolder());
        ServiceException ex = assertThrows(
                ServiceException.class,
                () -> service.register("Maya Lin", "maya@iwish.com", "Pass1234"));

        assertEquals(ErrorCode.EMAIL_TAKEN, ex.getErrorCode());
        assertEquals(AuthService.MSG_EMAIL_TAKEN, ex.getMessage());
    }

    @Test
    void login_validCredentials_storesUserInSessionHolder() {
        SessionHolder session = new SessionHolder();
        FakeTransport transport = new FakeTransport(req -> {
            LoginRequest payload = (LoginRequest) req.getPayload();
            assertEquals("maya@iwish.com", payload.getEmail());
            return Response.ok(req.getType(), req.getRequestId(),
                    new User(5, "Maya Lin", "maya@iwish.com"));
        });

        AuthService service = new AuthService(transport, session);
        User user = service.login(" MAYA@IWish.COM ", "Pass1234");

        assertEquals(user, session.getCurrentUser().orElseThrow());
        assertEquals(user, service.currentUser().orElseThrow());
    }

    @Test
    void login_wrongEmailAndWrongPassword_showSameMessage() {
        FakeTransport transport = new FakeTransport(req -> Response.error(
                req.getType(), req.getRequestId(), ErrorCode.INVALID_CREDENTIALS, "Bad creds"));

        AuthService service = new AuthService(transport, new SessionHolder());
        ServiceException wrongEmail = assertThrows(
                ServiceException.class,
                () -> service.login("nobody@iwish.com", "Pass1234"));
        ServiceException wrongPassword = assertThrows(
                ServiceException.class,
                () -> service.login("maya@iwish.com", "WrongPass1"));

        assertEquals(ErrorCode.INVALID_CREDENTIALS, wrongEmail.getErrorCode());
        assertEquals(ErrorCode.INVALID_CREDENTIALS, wrongPassword.getErrorCode());
        assertEquals(wrongEmail.getMessage(), wrongPassword.getMessage());
    }

    @Test
    void logout_whenConnected_sendsLogoutAndClearsSession() {
        SessionHolder session = new SessionHolder();
        session.setCurrentUser(new User(5, "Maya Lin", "maya@iwish.com"));
        FakeTransport transport = new FakeTransport(req -> {
            assertEquals(MessageType.AUTH_LOGOUT, req.getType());
            return Response.ok(req.getType(), req.getRequestId());
        });
        transport.connected = true;

        AuthService service = new AuthService(transport, session);
        service.logout();

        assertFalse(session.isLoggedIn());
        assertTrue(service.currentUser().isEmpty());
    }

    @Test
    void updateProfile_validFields_sendsUpdateAndReplacesSessionUser() {
        SessionHolder session = new SessionHolder();
        User oldUser = new User(5, "Maya Lin", "maya@iwish.com");
        session.setCurrentUser(oldUser);
        byte[] avatar = new byte[]{10, 20, 30};
        LocalDate birthDate = LocalDate.of(2003, 2, 26);

        FakeTransport transport = new FakeTransport(req -> {
            assertEquals(MessageType.AUTH_PROFILE_UPDATE, req.getType());
            UpdateProfileRequest payload = (UpdateProfileRequest) req.getPayload();
            assertArrayEquals(avatar, payload.getAvatar());
            assertFalse(payload.isRemoveAvatar());
            assertEquals(birthDate, payload.getBirthDate());
            return Response.ok(req.getType(), req.getRequestId(),
                    new User(5, "Maya Lin", "maya@iwish.com", avatar, birthDate));
        });

        AuthService service = new AuthService(transport, session);
        User updated = service.updateProfile(avatar, false, birthDate);

        assertArrayEquals(avatar, updated.getAvatar());
        assertEquals(birthDate, updated.getBirthDate());
        assertEquals(updated, session.getCurrentUser().orElseThrow());
    }

    @Test
    void updateProfile_birthDateRejected_keepsOldSessionUntilRefreshed() {
        SessionHolder session = new SessionHolder();
        User initial = new User(5, "Maya Lin", "maya@iwish.com");
        session.setCurrentUser(initial);
        LocalDate lockedDate = LocalDate.of(2001, 1, 5);

        FakeTransport transport = new FakeTransport(req -> {
            if (req.getType() == MessageType.AUTH_PROFILE_UPDATE) {
                return Response.error(req.getType(), req.getRequestId(),
                        ErrorCode.VALIDATION_FAILED, "Birth date is already set and cannot be changed");
            }
            return Response.ok(req.getType(), req.getRequestId(),
                    new User(5, "Maya Lin", "maya@iwish.com", null, lockedDate));
        });

        AuthService service = new AuthService(transport, session);
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.updateProfile(null, false, LocalDate.of(2002, 2, 2)));
        assertEquals(ErrorCode.VALIDATION_FAILED, ex.getErrorCode());
        assertEquals(initial, session.getCurrentUser().orElseThrow());

        User refreshed = service.getProfile();
        assertEquals(lockedDate, refreshed.getBirthDate());
        assertEquals(refreshed, session.getCurrentUser().orElseThrow());
    }

    private static final class FakeTransport implements ServerTransport {
        private final Function<Request, Response> responder;
        private boolean connected;

        private FakeTransport(Function<Request, Response> responder) {
            this.responder = responder;
        }

        @Override
        public Response send(Request request) {
            return responder.apply(request);
        }

        @Override
        public void connect() {
            connected = true;
        }

        @Override
        public void close() {
            connected = false;
        }

        @Override
        public boolean isConnected() {
            return connected;
        }
    }
}
