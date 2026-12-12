package iwish.client.core.navigation;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ChatRoomArgsTest {

    @Test
    void chatRoomArgs_avatarBytes_areDefensivelyCopied() {
        byte[] source = new byte[]{1, 2, 3, 4};
        ChatRoomArgs args = ChatRoomArgs.direct(7, "Mariam", source);

        source[0] = 99;
        byte[] firstRead = args.getFriendAvatar();
        assertArrayEquals(new byte[]{1, 2, 3, 4}, firstRead);

        firstRead[1] = 88;
        assertArrayEquals(new byte[]{1, 2, 3, 4}, args.getFriendAvatar());
    }
}
