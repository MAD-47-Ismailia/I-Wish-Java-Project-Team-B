package iwish.client.features.notification.application;

import static org.junit.jupiter.api.Assertions.*;

import iwish.client.core.network.ServerTransport;
import iwish.client.core.network.ServiceException;
import iwish.common.notification.MarkReadRequest;
import iwish.common.notification.Notification;
import iwish.common.protocol.ErrorCode;
import iwish.common.protocol.MessageType;
import iwish.common.protocol.Request;
import iwish.common.protocol.Response;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

    @Test
    void listNotifications_serverList_returnsNotifications() {
        ArrayList<Notification> items = new ArrayList<>();
        items.add(new Notification(2, "FRIEND_REQUEST", "Eslam sent you a friend request.", false));
        items.add(new Notification(1, "GIFT_COMPLETED", "Your gift was funded.", true));
        FakeTransport transport = FakeTransport.answering(items);
        NotificationService service = new NotificationService(transport);

        List<Notification> result = service.listNotifications();

        assertEquals(MessageType.NOTIFICATION_LIST, transport.lastRequest.getType());
        assertEquals(2, result.size());
        assertEquals(2, result.get(0).getNotificationId());
    }

    @Test
    void listNotifications_notSignedIn_throwsFriendlyMessage() {
        FakeTransport transport = FakeTransport.failing(ErrorCode.NOT_AUTHENTICATED);
        NotificationService service = new NotificationService(transport);

        ServiceException ex = null;
        try {
            service.listNotifications();
            fail("Expected ServiceException");
        } catch (ServiceException thrown) {
            ex = thrown;
        }

        assertEquals(ErrorCode.NOT_AUTHENTICATED, ex.getErrorCode());
        assertEquals(NotificationService.MSG_NOT_SIGNED_IN, ex.getMessage());
    }

    @Test
    void markRead_unreadNotification_sendsIdAndReturnsTrue() {
        FakeTransport transport = FakeTransport.answering(1);
        NotificationService service = new NotificationService(transport);

        boolean changed = service.markRead(7);

        MarkReadRequest payload = (MarkReadRequest) transport.lastRequest.getPayload();
        assertEquals(MessageType.NOTIFICATION_MARK_READ, transport.lastRequest.getType());
        assertEquals(7, payload.getNotificationId());
        assertFalse(payload.isAll());
        assertTrue(changed);
    }

    @Test
    void markRead_alreadyRead_returnsFalse() {
        NotificationService service = new NotificationService(FakeTransport.answering(0));

        assertFalse(service.markRead(7));
    }

    @Test
    void markAllRead_sendsAllFlagAndReturnsChangedCount() {
        FakeTransport transport = FakeTransport.answering(3);
        NotificationService service = new NotificationService(transport);

        int changed = service.markAllRead();

        assertTrue(((MarkReadRequest) transport.lastRequest.getPayload()).isAll());
        assertEquals(3, changed);
    }

    @Test
    void markRead_invalidId_throwsFriendlyMessage() {
        NotificationService service = new NotificationService(FakeTransport.failing(ErrorCode.VALIDATION_FAILED));

        ServiceException ex = null;
        try {
            service.markRead(-1);
            fail("Expected ServiceException");
        } catch (ServiceException thrown) {
            ex = thrown;
        }

        assertEquals(NotificationService.MSG_INVALID_ID, ex.getMessage());
    }

    private static final class FakeTransport implements ServerTransport {
        private final Serializable payload;
        private final ErrorCode error;
        private Request lastRequest;

        private FakeTransport(Serializable payload, ErrorCode error) {
            this.payload = payload;
            this.error = error;
        }

        static FakeTransport answering(Serializable payload) {
            return new FakeTransport(payload, null);
        }

        static FakeTransport failing(ErrorCode error) {
            return new FakeTransport(null, error);
        }

        @Override
        public Response send(Request request) {
            lastRequest = request;
            if (error != null) {
                return Response.error(request.getType(), request.getRequestId(), error, "server says no");
            }
            return Response.ok(request.getType(), request.getRequestId(), payload);
        }

        @Override
        public void connect() {
        }

        @Override
        public void close() {
        }

        @Override
        public boolean isConnected() {
            return true;
        }
    }
}
