package iwish.client.features.auth.presentation;

import iwish.client.core.navigation.NavigationAware;
import iwish.client.core.navigation.Navigator;
import iwish.client.core.navigation.Screen;
import iwish.client.core.presentation.Motion;
import java.util.Objects;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public final class SessionNoticeController implements NavigationAware<Screen> {

    private final Navigator navigator;

    @FXML
    private VBox noticeCard;

    @FXML
    private Region noticeIcon;

    @FXML
    private Label noticeTitleLabel;

    @FXML
    private Label noticeMessageLabel;

    @FXML
    private Button signInAgainButton;

    @FXML
    private Hyperlink changeServerLink;

    private Screen noticeType = Screen.SESSION_REPLACED;

    public SessionNoticeController(Navigator navigator) {
        this.navigator = Objects.requireNonNull(navigator, "navigator");
    }

    @FXML
    private void initialize() {
        Motion.attachButtonEffects(signInAgainButton);
        Motion.enterCard(noticeCard);
        applyContent();
    }

    @Override
    public void onNavigated(Screen args) {
        if (args == Screen.CONNECTION_LOST || args == Screen.SESSION_REPLACED) {
            this.noticeType = args;
        }
        applyContent();
    }

    @FXML
    private void onSignInAgainButtonClicked(ActionEvent event) {
        navigator.clearHistory();
        navigator.show(Screen.LOGIN);
    }

    @FXML
    private void onChangeServerClicked(ActionEvent event) {
        navigator.showServerAddressDialog();
    }

    private void applyContent() {
        if (noticeTitleLabel == null || noticeMessageLabel == null) {
            return;
        }
        boolean lost = noticeType == Screen.CONNECTION_LOST;
        noticeIcon.getStyleClass().removeAll("notice-icon-replaced", "notice-icon-lost");
        noticeIcon.getStyleClass().add(lost ? "notice-icon-lost" : "notice-icon-replaced");
        if (lost) {
            noticeTitleLabel.setText("Connection lost");
            noticeMessageLabel.setText("We lost contact with the server, so your session was closed. Check your connection and sign in again.");
            changeServerLink.setVisible(true);
            changeServerLink.setManaged(true);
        } else {
            noticeTitleLabel.setText("Session replaced");
            noticeMessageLabel.setText("Your account was signed in on another device, so this session has been signed out.");
            changeServerLink.setVisible(false);
            changeServerLink.setManaged(false);
        }
    }
}
