package iwish.client.features.profile.presentation;

import static org.junit.jupiter.api.Assertions.*;

import iwish.common.auth.User;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ProfileStateTest {

    @Test
    void applyUser_copiesNameEmailPhotoAndBirthDate() {
        ProfileState state = new ProfileState();

        state.applyUser(new User(1, "Maya Lin", "maya@iwish.com", null, null));
        assertEquals("Maya Lin", state.fullNameProperty().get());
        assertEquals("maya@iwish.com", state.emailProperty().get());
        assertNull(state.birthDateProperty().get());
        assertFalse(state.hasAvatarProperty().get());

        LocalDate birthDate = LocalDate.of(2003, 2, 26);
        state.applyUser(new User(1, "Maya Lin", "maya@iwish.com", new byte[]{1, 2, 3}, birthDate));
        assertEquals(birthDate, state.birthDateProperty().get());
        assertTrue(state.hasAvatarProperty().get());
    }
}
