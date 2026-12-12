package iwish.client.core.network;

import static org.junit.jupiter.api.Assertions.*;

import iwish.client.core.event.EventBus;
import iwish.common.auth.User;
import iwish.common.protocol.Event;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ServerConnectionTest {

    @TempDir
    Path tempDir;

    @Test
    void writeAndReadFrame_validRequestAndResponse_roundTripsCleanly() throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Request request = Request.of(MessageType.SYSTEM_PING, "hello");
        try (DataOutputStream out = new DataOutputStream(baos)) {
            ServerConnection.writeFrame(out, request);
        }

        Object decoded;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(baos.toByteArray()))) {
            decoded = ServerConnection.readFrame(in);
        }
        assertEquals(request, decoded);
    }

    @Test
    void readFrame_exceedsOneMegabyte_throwsIOExceptionBeforeAllocating() throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(baos)) {
            out.writeInt(ClientConfig.MAX_FRAME_BYTES + 1);
        }

        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(baos.toByteArray()))) {
            assertThrows(IOException.class, () -> ServerConnection.readFrame(in));
        }
    }

    @Test
    void readFrame_disallowedClass_rejectedByObjectInputFilter() throws Exception {
        ByteArrayOutputStream objBytes = new ByteArrayOutputStream();
        try (ObjectOutputStream oos = new ObjectOutputStream(objBytes)) {
            oos.writeObject(new File("secret.txt"));
        }
        byte[] raw = objBytes.toByteArray();

        ByteArrayOutputStream framed = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(framed)) {
            out.writeInt(raw.length);
            out.write(raw);
        }

        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(framed.toByteArray()))) {
            assertThrows(InvalidClassException.class, () -> ServerConnection.readFrame(in));
        }
    }

    @Test
    void send_responseMatchesRequestIdAndEventRoutedToEventBus() throws Exception {
        try (ServerSocket server = new ServerSocket(0)) {
            Thread serverThread = new Thread(() -> {
                try (Socket client = server.accept();
                     DataInputStream in = new DataInputStream(client.getInputStream());
                     DataOutputStream out = new DataOutputStream(client.getOutputStream())) {
                    Request req = (Request) ServerConnection.readFrame(in);
                    ServerConnection.writeFrame(out, Event.of(MessageType.EVENT_FRIENDS_CHANGED));
                    ServerConnection.writeFrame(out, Response.ok(
                            req.getType(), req.getRequestId(), new User(1, "Maya", "maya@iwish.com")));
                } catch (Exception ignored) {
                    // Test server finishes.
                }
            });
            serverThread.setDaemon(true);
            serverThread.start();

            Path props = tempDir.resolve("client.properties");
            ClientConfig config = ClientConfig.loadFrom(props, new String[]{"--server=127.0.0.1:" + server.getLocalPort()});
            EventBus eventBus = new EventBus();
            CountDownLatch eventLatch = new CountDownLatch(1);
            AtomicReference<Event> receivedEvent = new AtomicReference<>();
            eventBus.subscribe(MessageType.EVENT_FRIENDS_CHANGED, e -> {
                receivedEvent.set(e);
                eventLatch.countDown();
            });

            try (ServerConnection conn = new ServerConnection(config, new ResponseRouter(), eventBus)) {
                Response response = conn.send(Request.of(MessageType.SYSTEM_PING));
                assertTrue(response.isSuccess());
                assertEquals("maya@iwish.com", ((User) response.getPayload()).getEmail());
                assertTrue(eventLatch.await(3, TimeUnit.SECONDS));
                assertEquals(MessageType.EVENT_FRIENDS_CHANGED, receivedEvent.get().getType());
            }
        }
    }

    @Test
    void send_serverDisconnectsWhilePending_failsWithServiceException() throws Exception {
        try (ServerSocket server = new ServerSocket(0)) {
            Thread serverThread = new Thread(() -> {
                try (Socket client = server.accept();
                     DataInputStream in = new DataInputStream(client.getInputStream())) {
                    ServerConnection.readFrame(in);
                    // Close without replying.
                } catch (Exception ignored) {
                    // Expected.
                }
            });
            serverThread.setDaemon(true);
            serverThread.start();

            Path props = tempDir.resolve("client.properties");
            ClientConfig config = ClientConfig.loadFrom(props, new String[]{"--server=127.0.0.1:" + server.getLocalPort()});
            try (ServerConnection conn = new ServerConnection(config, new ResponseRouter(), new EventBus())) {
                ServiceException ex = assertThrows(
                        ServiceException.class,
                        () -> conn.send(Request.of(MessageType.SYSTEM_PING)));
                assertTrue(ex.isConnectionError());
            }
        }
    }

    @Test
    void loadFrom_missingProperties_createsDefaultsAndAppliesCliOverride() {
        Path props = tempDir.resolve("client.properties");
        ClientConfig defaults = ClientConfig.loadFrom(props, null);
        assertTrue(Files.isRegularFile(props));
        assertEquals("localhost", defaults.getHost());
        assertEquals(5005, defaults.getPort());
        assertTrue(defaults.isAnimationsEnabled());

        ClientConfig overridden = ClientConfig.loadFrom(props, new String[]{"--server=192.168.1.44:6006"});
        assertEquals("192.168.1.44", overridden.getHost());
        assertEquals(6006, overridden.getPort());
    }
}
