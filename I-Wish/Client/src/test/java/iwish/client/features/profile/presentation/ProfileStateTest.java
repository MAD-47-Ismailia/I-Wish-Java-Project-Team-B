package iwish.client.features.profile.presentation;

import static org.junit.jupiter.api.Assertions.*;

import iwish.common.auth.User;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ProfileStateTest {

    @Test
    void applyUser_birthDateEmptyVsSet_formatsAndShowsEditorOnlyWhenEmpty() {
        ProfileState state = new ProfileState();

        User withoutBirthDate = new User(1, "Maya Lin", "maya@iwish.com", null, null);
        state.applyUser(withoutBirthDate);
        assertEquals("Maya Lin", state.fullNameProperty().get());
        assertEquals("maya@iwish.com", state.emailProperty().get());
        assertEquals("Not set", state.formattedBirthDateProperty().get());
        assertTrue(state.birthDateEditableProperty().get());
        assertFalse(state.hasAvatarProperty().get());

        User withBirthDate = new User(1, "Maya Lin", "maya@iwish.com", new byte[]{1, 2, 3}, LocalDate.of(2003, 2, 26));
        state.applyUser(withBirthDate);
        assertEquals("26 February 2003", state.formattedBirthDateProperty().get());
        assertFalse(state.birthDateEditableProperty().get());
        assertTrue(state.hasAvatarProperty().get());
    }

    @Test
    void setFriendsCount_successAndFailure_updatesTextSafely() {
        ProfileState state = new ProfileState();
        state.friendsLoadingProperty().set(true);
        state.setFriendsCount(12);
        assertFalse(state.friendsLoadingProperty().get());
        assertEquals("12 friends", state.friendsCountTextProperty().get());

        state.setFriendsCount(1);
        assertEquals("1 friend", state.friendsCountTextProperty().get());

        state.setFriendsFailure();
        assertEquals("-", state.friendsCountTextProperty().get());
    }
}
