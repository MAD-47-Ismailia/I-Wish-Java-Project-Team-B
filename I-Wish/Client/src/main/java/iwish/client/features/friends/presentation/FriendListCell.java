package iwish.client.features.friends.presentation;

import iwish.client.core.presentation.AvatarView;
import iwish.client.core.presentation.ResponsiveLayout;
import iwish.client.features.friends.application.Friend;
import java.util.Locale;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public final class FriendListCell extends ListCell<Friend> {

    @Override
    protected void updateItem(Friend friend, boolean empty) {
        super.updateItem(friend, empty);
        if (empty || friend == null) {
            setText(null);
            setGraphic(null);
            return;
        }
        AvatarView avatar = new AvatarView(ResponsiveLayout.AVATAR_MEDIUM);
        avatar.setAvatar(friend.avatar(), friend.displayName());
        Label dot = new Label();
        dot.getStyleClass().add(friend.online() ? "presence-dot-online" : "presence-dot-offline");
        StackPane avatarWithDot = new StackPane(avatar, dot);
        StackPane.setAlignment(dot, Pos.BOTTOM_RIGHT);

        Label name = new Label(friend.displayName());
        name.getStyleClass().add("contact-name");
        Label presence = new Label(friend.online() ? "Online" : "Offline");
        presence.getStyleClass().add("contact-presence");

        HBox row = new HBox(avatarWithDot, new VBox(2, name, presence));
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("contact-row");
        setText(null);
        setGraphic(row);
    }

    static String initial(String name) {
        return name == null || name.isBlank() ? "?" : name.strip().substring(0, 1).toUpperCase(Locale.ROOT);
    }
}
