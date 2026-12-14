package iwish.server.features.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import iwish.server.core.db.Database;
import iwish.server.features.chat.data.JdbcChatDeletionRepository;
import iwish.server.features.chat.data.JdbcChatRoomRepository;
import iwish.server.features.chat.data.JdbcMessageRepository;
import iwish.server.features.chat.domain.RoomUnread;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UnreadMarkerTest {
    private static final int SENDER = 2;
    private static final int READER = 3;

    private Database database;
    private Connection connection;
    private JdbcChatRoomRepository rooms;
    private JdbcMessageRepository messages;
    private int roomId;
    private String name;

    @BeforeEach
    void setUp() throws SQLException {
        name = "unread" + UUID.randomUUID().toString().replace("-", "");
        database = Database.inMemory(name);
        database.initialize();
        connection = DriverManager.getConnection("jdbc:derby:memory:" + name);
        rooms = new JdbcChatRoomRepository(() -> connection);
        messages = new JdbcMessageRepository(() -> connection);
        try (Statement st = connection.createStatement();
             ResultSet rs = st.executeQuery("SELECT chat_room_id FROM chat_rooms WHERE type = 'DIRECT' "
                     + "AND user_low_id = " + SENDER + " AND user_high_id = " + READER)) {
            rs.next();
            roomId = rs.getInt(1);
        }
    }

    @AfterEach
    void tearDown() throws SQLException {
        connection.close();
        database.shutdown();
    }

    @Test
    void messageSentRightAfterMarkReadIsCountedEveryTime() throws SQLException {
        for (int i = 0; i < 50; i++) {
            send();
            rooms.markRead(roomId, READER);
            send();
            assertEquals(1, unread(READER));
            rooms.markRead(roomId, READER);
            assertEquals(0, unread(READER));
        }
    }

    @Test
    void clearingTheRoomResetsUnreadUntilANewMessageArrives() throws SQLException {
        send();
        send();
        new JdbcChatDeletionRepository(() -> connection).clearRoomFor(roomId, READER);
        assertEquals(0, unread(READER));
        send();
        assertEquals(1, unread(READER));
    }

    private int unread(int userId) {
        for (RoomUnread entry : rooms.findDirectRoomsWithUnread(userId)) {
            if (entry.getRoomId() == roomId) {
                return entry.getUnreadCount();
            }
        }
        return -1;
    }

    private void send() {
        messages.insert(roomId, SENDER, "hello");
    }
}
