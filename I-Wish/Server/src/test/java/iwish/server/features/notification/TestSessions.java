package iwish.server.features.notification;

import iwish.server.core.net.ClientHandler;
import iwish.server.core.net.RequestDispatcher;
import iwish.server.core.net.SessionRegistry;
import java.net.Socket;
import java.util.function.Consumer;

/** Builds a signed-in ClientHandler without a real network connection (for tests). */
final class TestSessions {

    private TestSessions() {
    }

    static ClientHandler signedIn(int userId, RequestDispatcher dispatcher, SessionRegistry sessions) {
        ClientHandler handler = new ClientHandler(userId, new Socket(), dispatcher, sessions,
                new IgnoreHandler(), new IgnoreText(), new DoNothing());
        handler.setAuthenticatedUser(userId, "User " + userId);
        return handler;
    }

    private static class IgnoreHandler implements Consumer<ClientHandler> {
        @Override
        public void accept(ClientHandler handler) {
        }
    }

    private static class IgnoreText implements Consumer<String> {
        @Override
        public void accept(String text) {
        }
    }

    private static class DoNothing implements Runnable {
        @Override
        public void run() {
        }
    }
}
