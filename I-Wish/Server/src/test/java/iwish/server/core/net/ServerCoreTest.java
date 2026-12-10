package iwish.server.core.net;

import static org.junit.jupiter.api.Assertions.*;

import iwish.common.auth.LoginRequest;
import iwish.common.auth.RegisterRequest;
import iwish.common.auth.User;
import iwish.common.protocol.Event;
import iwish.common.protocol.Message;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import iwish.server.ServerConfig;
import iwish.server.core.AppContext;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ServerCoreTest {

    @TempDir
    Path tempDir;

    private AppContext context;

    @AfterEach
    void tearDown() {
        if (context != null) {
            context.shutdown();
        }
    }

    @Test
    void startStopStart_ephemeralPort_acceptsAndStopsAndRebinds() throws Exception {
        ServerConfig config = new ServerConfig(0, tempDir);
        context = new AppContext(config);
        context.initialize();
        ServerCore server = context.getServerCore();

        server.start();
        assertTrue(server.isRunning());
        int firstPort = server.getPort();
        assertTrue(firstPort > 0);

        try (Socket socket = new Socket("127.0.0.1", firstPort)) {
            Response ping = sendAndReadResponse(socket, Request.of(MessageType.SYSTEM_PING));
            assertTrue(ping.isSuccess());
        }

        server.stop();
        assertFalse(server.isRunning());

        server.start();
        assertTrue(server.isRunning());
        int secondPort = server.getPort();
        try (Socket socket = new Socket("127.0.0.1", secondPort)) {
            Response ping = sendAndReadResponse(socket, Request.of(MessageType.SYSTEM_PING));
            assertTrue(ping.isSuccess());
        }
    }

    @Test
    void oversizedFrame_overOneMegabyte_rejectedAndConnectionClosed() throws Exception {
        ServerConfig config = new ServerConfig(0, tempDir);
        context = new AppContext(config);
        context.initialize();
        ServerCore server = context.getServerCore();
        server.start();

        try (Socket socket = new Socket("127.0.0.1", server.getPort())) {
            socket.setSoTimeout(3000);
            DataOutputStream out = new DataOutputStream(socket.getOutputStream());
            DataInputStream in = new DataInputStream(socket.getInputStream());

            out.writeInt(ServerConfig.MAX_FRAME_BYTES + 1);
            out.flush();

            assertThrows(IOException.class, in::readInt);
        }
    }

    @Test
    void secondLogin_tcpClients_replacesOldSessionWithEventAndClosesOldSocket() throws Exception {
        ServerConfig config = new ServerConfig(0, tempDir);
        context = new AppContext(config);
        context.initialize();
        context.getServerCore().start();
        int port = context.getServerCore().getPort();

        context.getAuthService().register("Replace Me", "replace@example.com", "Password123");

        try (Socket first = new Socket("127.0.0.1", port);
             Socket second = new Socket("127.0.0.1", port)) {
            first.setSoTimeout(3000);
            second.setSoTimeout(3000);

            Response r1 = sendAndReadResponse(first,
                    Request.of(MessageType.AUTH_LOGIN, new LoginRequest("replace@example.com", "Password123")));
            assertTrue(r1.isSuccess());

            Response r2 = sendAndReadResponse(second,
                    Request.of(MessageType.AUTH_LOGIN, new LoginRequest("replace@example.com", "Password123")));
            assertTrue(r2.isSuccess());

            Message pushed = readMessage(first);
            assertInstanceOf(Event.class, pushed);
            assertEquals(MessageType.EVENT_SESSION_REPLACED, pushed.getType());
            assertThrows(EOFException.class, () -> readMessage(first));
        }
    }

    @Test
    void fiveSimultaneousClients_oneBrokenClient_doesNotAffectOthers() throws Exception {
        ServerConfig config = new ServerConfig(0, tempDir);
        context = new AppContext(config);
        context.initialize();
        context.getServerCore().start();
        int port = context.getServerCore().getPort();

        // Bad client sends oversized frame and drops
        try (Socket badClient = new Socket("127.0.0.1", port)) {
            badClient.setSoTimeout(2000);
            DataOutputStream out = new DataOutputStream(badClient.getOutputStream());
            out.writeInt(ServerConfig.MAX_FRAME_BYTES + 10);
            out.flush();
        }

        ExecutorService pool = Executors.newFixedThreadPool(5);
        try {
            List<Callable<User>> tasks = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                int idx = i;
                tasks.add(() -> {
                    try (Socket socket = new Socket("127.0.0.1", port)) {
                        socket.setSoTimeout(5000);
                        String email = "client" + idx + "@example.com";
                        Response reg = sendAndReadResponse(socket, Request.of(
                                MessageType.AUTH_REGISTER,
                                new RegisterRequest("Client " + idx, email, "Password123")));
                        assertTrue(reg.isSuccess());

                        Response login = sendAndReadResponse(socket, Request.of(
                                MessageType.AUTH_LOGIN,
                                new LoginRequest(email, "Password123")));
                        assertTrue(login.isSuccess());
                        return (User) login.getPayload();
                    }
                });
            }

            List<Future<User>> futures = pool.invokeAll(tasks);
            for (Future<User> future : futures) {
                User user = future.get();
                assertNotNull(user);
                assertTrue(user.getId() > 0);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    private static Response sendAndReadResponse(Socket socket, Request request) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(request);
            oos.flush();
        }
        byte[] bytes = baos.toByteArray();
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());
        out.writeInt(bytes.length);
        out.write(bytes);
        out.flush();

        Message message = readMessage(socket);
        assertInstanceOf(Response.class, message);
        return (Response) message;
    }

    private static Message readMessage(Socket socket) throws Exception {
        DataInputStream in = new DataInputStream(socket.getInputStream());
        int len = in.readInt();
        byte[] bytes = new byte[len];
        in.readFully(bytes);
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            return (Message) ois.readObject();
        }
    }
}
