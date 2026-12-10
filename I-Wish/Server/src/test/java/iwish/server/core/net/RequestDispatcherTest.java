package iwish.server.core.net;

import static org.junit.jupiter.api.Assertions.*;

import iwish.common.auth.LoginRequest;
import iwish.common.auth.User;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.Event;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.core.db.Database;
import iwish.server.core.db.TransactionRunner;
import iwish.server.features.auth.application.AuthService;
import iwish.server.features.auth.application.PasswordHasher;
import iwish.server.features.auth.data.UserRepository;
import iwish.server.features.auth.handler.LoginHandler;
import iwish.server.features.auth.handler.LogoutHandler;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RequestDispatcherTest {

    @Test
    void dispatch_unknownType_returnsErrorEchoingRequestId() {
        RequestDispatcher dispatcher = new RequestDispatcher();
        Request request = new Request(MessageType.WISHLIST_LIST_CATALOG, "req-unknown-1", null);

        Response response = dispatcher.dispatch(request, null);

        assertFalse(response.isSuccess());
        assertEquals("req-unknown-1", response.getRequestId());
        assertEquals(ErrorCode.NOT_FOUND, response.getError());
    }

    @Test
    void dispatch_malformedRequest_returnsValidationFailed() {
        RequestDispatcher dispatcher = new RequestDispatcher();
        Request blankId = new Request(MessageType.SYSTEM_PING, "   ", null);

        Response nullResponse = dispatcher.dispatch(null, null);
        Response blankIdResponse = dispatcher.dispatch(blankId, null);

        assertFalse(nullResponse.isSuccess());
        assertEquals(ErrorCode.VALIDATION_FAILED, nullResponse.getError());
        assertFalse(blankIdResponse.isSuccess());
        assertEquals(ErrorCode.VALIDATION_FAILED, blankIdResponse.getError());
    }

    @Test
    void dispatch_protectedRequestWithoutSession_returnsNotAuthenticated() {
        RequestDispatcher dispatcher = new RequestDispatcher();
        dispatcher.register(MessageType.AUTH_LOGOUT, (req, session) -> Response.ok(req.getType(), req.getRequestId()));
        ClientHandler unauthenticated = new ClientHandler(
                1L, new Socket(), dispatcher, new SessionRegistry(), c -> {}, m -> {}, () -> {});

        Response response = dispatcher.dispatch(new Request(MessageType.AUTH_LOGOUT, "req-auth-1", null), unauthenticated);

        assertFalse(response.isSuccess());
        assertEquals("req-auth-1", response.getRequestId());
        assertEquals(ErrorCode.NOT_AUTHENTICATED, response.getError());
    }

    @Test
    void dispatch_handlerThrows_returnsErrorAndDispatcherKeepsWorking() {
        RequestDispatcher dispatcher = new RequestDispatcher();
        dispatcher.register(MessageType.SYSTEM_PING, (req, session) -> {
            if ("boom".equals(req.getPayload())) {
                throw new IllegalStateException("Simulated handler crash");
            }
            return Response.ok(MessageType.SYSTEM_PING, req.getRequestId(), "pong");
        });

        Response failed = dispatcher.dispatch(new Request(MessageType.SYSTEM_PING, "req-1", "boom"), null);
        Response recovered = dispatcher.dispatch(new Request(MessageType.SYSTEM_PING, "req-2", "ok"), null);

        assertFalse(failed.isSuccess());
        assertEquals("req-1", failed.getRequestId());
        assertEquals(ErrorCode.SERVER_ERROR, failed.getError());

        assertTrue(recovered.isSuccess());
        assertEquals("req-2", recovered.getRequestId());
        assertEquals("pong", recovered.getPayload());
    }

    @Test
    void protocolEnvelopes_serializeDeserialize_preserveEquality() throws Exception {
        User user = new User(1, "Mariam", "mariam@iwish.com");
        Request request = new Request(MessageType.AUTH_LOGIN, "r-123", new LoginRequest("mariam@iwish.com", "Pass1234"));
        Response response = Response.ok(MessageType.AUTH_LOGIN, "r-123", user);
        Event event = Event.of(MessageType.EVENT_SESSION_REPLACED);

        assertEquals(request, roundTrip(request));
        assertEquals(response, roundTrip(response));
        assertEquals(event, roundTrip(event));
    }

    @Test
    void login_secondLogin_replacesFirstSessionAndLogoutRemovesIt(@TempDir Path tempDir) {
        Database database = new Database(tempDir.resolve("dispatch-db"));
        database.initialize();
        try {
            AuthService authService = new AuthService(
                    new UserRepository(new TransactionRunner(database)), new PasswordHasher());
            User registered = authService.register("Session User", "session@example.com", "Password123");

            SessionRegistry registry = new SessionRegistry();
            RequestDispatcher dispatcher = new RequestDispatcher();
            dispatcher.register(MessageType.AUTH_LOGIN, new LoginHandler(authService, registry));
            dispatcher.register(MessageType.AUTH_LOGOUT, new LogoutHandler(authService, registry));

            ClientHandler first = new ClientHandler(
                    1L, new Socket(), dispatcher, registry, c -> {}, m -> {}, () -> {});
            ClientHandler second = new ClientHandler(
                    2L, new Socket(), dispatcher, registry, c -> {}, m -> {}, () -> {});

            Response login1 = dispatcher.dispatch(
                    new Request(MessageType.AUTH_LOGIN, "l-1", new LoginRequest("session@example.com", "Password123")),
                    first);
            assertTrue(login1.isSuccess());
            assertTrue(registry.isOnline(registered.getId()));

            Response login2 = dispatcher.dispatch(
                    new Request(MessageType.AUTH_LOGIN, "l-2", new LoginRequest("session@example.com", "Password123")),
                    second);
            assertTrue(login2.isSuccess());
            assertTrue(registry.isOnline(registered.getId()));
            assertNull(first.getUserId());
            assertEquals(registered.getId(), second.getUserId());

            Response logout = dispatcher.dispatch(new Request(MessageType.AUTH_LOGOUT, "out-1", null), second);
            assertTrue(logout.isSuccess());
            assertFalse(registry.isOnline(registered.getId()));
            assertNull(second.getUserId());
        } finally {
            database.shutdown();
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
