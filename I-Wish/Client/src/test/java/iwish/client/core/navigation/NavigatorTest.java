package iwish.client.core.navigation;

import static org.junit.jupiter.api.Assertions.*;

import iwish.common.chat.ChatRoomType;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NavigatorTest {

    @Test
    void navigateTo_chatRoomTwice_secondFriendReplacesFirst() {
        RecordingController roomController = new RecordingController();
        Navigator navigator = new Navigator((screen, args, animate) -> roomController);

        ChatRoomArgs firstFriend = ChatRoomArgs.direct(2, "Mariam", null);
        ChatRoomArgs secondFriend = ChatRoomArgs.direct(4, "Eslam", new byte[]{1, 2, 3});

        navigator.navigateTo(Screen.FRIENDS, null);
        navigator.navigateTo(Screen.CHAT_ROOM, firstFriend);
        assertEquals(firstFriend, roomController.lastArgs);

        assertTrue(navigator.back());
        navigator.navigateTo(Screen.CHAT_ROOM, secondFriend);

        assertEquals(secondFriend, roomController.lastArgs);
        assertEquals("Eslam", roomController.lastArgs.getFriendName());
        assertEquals(4, roomController.lastArgs.getFriendId());
        assertEquals(ChatRoomType.DIRECT, roomController.lastArgs.getRoomType());
    }

    @Test
    void navigateTo_chatRoomWithoutArgs_failsSafely() {
        List<Screen> renderedScreens = new ArrayList<>();
        Navigator navigator = new Navigator((screen, args, animate) -> {
            renderedScreens.add(screen);
            return new Object();
        });

        assertDoesNotThrow(() -> navigator.navigateTo(Screen.CHAT_ROOM, null));
        assertEquals(List.of(Screen.CHAT_LIST), renderedScreens);
        assertEquals(Screen.CHAT_LIST, navigator.getCurrentScreen().orElseThrow());
    }

    @Test
    void back_afterOpeningRoom_returnsToPreviousScreen() {
        RecordingController roomController = new RecordingController();
        Navigator navigator = new Navigator((screen, args, animate) ->
                screen == Screen.CHAT_ROOM ? roomController : new Object());

        navigator.navigateTo(Screen.HOME, null);
        navigator.navigateTo(Screen.FRIENDS, null);
        navigator.navigateTo(Screen.CHAT_ROOM, ChatRoomArgs.direct(2, "Mariam", null));

        assertTrue(navigator.canGoBack());
        assertTrue(navigator.back());
        assertEquals(Screen.FRIENDS, navigator.getCurrentScreen().orElseThrow());

        assertTrue(navigator.back());
        assertEquals(Screen.HOME, navigator.getCurrentScreen().orElseThrow());
        assertFalse(navigator.canGoBack());
    }

    @Test
    void clearHistory_afterLogout_backDoesNothing() {
        Navigator navigator = new Navigator((screen, args, animate) -> new Object());

        navigator.navigateTo(Screen.LOGIN, null);
        navigator.navigateTo(Screen.HOME, null);
        navigator.navigateTo(Screen.NOTIFICATIONS, null);
        assertTrue(navigator.canGoBack());

        navigator.performLogout();

        assertEquals(Screen.LOGIN, navigator.getCurrentScreen().orElseThrow());
        assertFalse(navigator.canGoBack());
        assertFalse(navigator.back());
        assertEquals(Screen.LOGIN, navigator.getCurrentScreen().orElseThrow());
    }

    @Test
    void navigateTo_profileAndBack_opensProfileAndReturnsToPrevious() {
        Navigator navigator = new Navigator((screen, args, animate) -> new Object());

        navigator.navigateTo(Screen.HOME, null);
        navigator.navigateTo(Screen.PROFILE, null);
        assertEquals(Screen.PROFILE, navigator.getCurrentScreen().orElseThrow());
        assertTrue(navigator.canGoBack());

        assertTrue(navigator.back());
        assertEquals(Screen.HOME, navigator.getCurrentScreen().orElseThrow());
    }

    @Test
    void navigateTo_videoScreensWithoutArgs_fallBackToNotifications() {
        List<Screen> renderedScreens = new ArrayList<>();
        Navigator navigator = new Navigator((screen, args, animate) -> {
            renderedScreens.add(screen);
            return new Object();
        });

        assertDoesNotThrow(() -> navigator.navigateTo(Screen.SEND_VIDEO, null));
        assertDoesNotThrow(() -> navigator.navigateTo(Screen.VIDEO_PLAYER, null));
        assertEquals(List.of(Screen.NOTIFICATIONS, Screen.NOTIFICATIONS), renderedScreens);
        assertEquals(Screen.NOTIFICATIONS, navigator.getCurrentScreen().orElseThrow());
    }

    private static final class RecordingController implements NavigationAware<ChatRoomArgs> {
        private ChatRoomArgs lastArgs;

        @Override
        public void onNavigated(ChatRoomArgs args) {
            this.lastArgs = args;
        }
    }
}
