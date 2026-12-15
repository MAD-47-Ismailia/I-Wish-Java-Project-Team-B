package iwish.client.core.presentation;

import java.io.ByteArrayInputStream;
import java.util.Locale;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;

public final class AvatarView extends StackPane {

    private final Circle clipCircle = new Circle();
    private final StackPane fallbackPane = new StackPane();
    private final Region personIcon = new Region();
    private final Label initialsLabel = new Label();
    private final ImageView imageView = new ImageView();

    private double size;

    public AvatarView() {
        this(ResponsiveLayout.AVATAR_MEDIUM);
    }

    public AvatarView(double size) {
        getStyleClass().add("avatar-view");
        fallbackPane.getStyleClass().add("avatar-fallback");
        personIcon.getStyleClass().add("avatar-person-icon");
        initialsLabel.getStyleClass().add("avatar-initials");

        fallbackPane.setAlignment(Pos.CENTER);
        fallbackPane.getChildren().addAll(personIcon, initialsLabel);

        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);
        imageView.setVisible(false);
        imageView.setManaged(false);

        getChildren().addAll(fallbackPane, imageView);
        setClip(clipCircle);
        setSize(size);
        setAvatar(null, null);
    }

    public void setSize(double size) {
        this.size = Math.max(16.0, size);
        setMinSize(this.size, this.size);
        setPrefSize(this.size, this.size);
        setMaxSize(this.size, this.size);

        double radius = this.size / 2.0;
        clipCircle.setCenterX(radius);
        clipCircle.setCenterY(radius);
        clipCircle.setRadius(radius);

        fallbackPane.setMinSize(this.size, this.size);
        fallbackPane.setPrefSize(this.size, this.size);
        fallbackPane.setMaxSize(this.size, this.size);

        imageView.setFitWidth(this.size);
        imageView.setFitHeight(this.size);

        double iconSize = Math.max(12.0, this.size * 0.48);
        personIcon.setMinSize(iconSize, iconSize);
        personIcon.setPrefSize(iconSize, iconSize);
        personIcon.setMaxSize(iconSize, iconSize);
    }

    public double getSize() {
        return size;
    }

    public void setAvatar(byte[] avatarBytes, String displayName) {
        Image decoded = decodeImage(avatarBytes);
        if (decoded != null) {
            double side = Math.min(decoded.getWidth(), decoded.getHeight());
            if (side > 0) {
                double offsetX = (decoded.getWidth() - side) / 2.0;
                double offsetY = (decoded.getHeight() - side) / 2.0;
                imageView.setViewport(new Rectangle2D(offsetX, offsetY, side, side));
            } else {
                imageView.setViewport(null);
            }
            imageView.setImage(decoded);
            imageView.setVisible(true);
            imageView.setManaged(true);
            fallbackPane.setVisible(false);
            fallbackPane.setManaged(false);
            return;
        }

        imageView.setImage(null);
        imageView.setVisible(false);
        imageView.setManaged(false);
        fallbackPane.setVisible(true);
        fallbackPane.setManaged(true);

        String initials = extractInitials(displayName);
        if (initials.isEmpty()) {
            initialsLabel.setVisible(false);
            initialsLabel.setManaged(false);
            personIcon.setVisible(true);
            personIcon.setManaged(true);
        } else {
            initialsLabel.setText(initials);
            initialsLabel.setVisible(true);
            initialsLabel.setManaged(true);
            personIcon.setVisible(false);
            personIcon.setManaged(false);
        }
    }

    public static String extractInitials(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, 1).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }

    private static Image decodeImage(byte[] avatarBytes) {
        if (avatarBytes == null || avatarBytes.length == 0) {
            return null;
        }
        try {
            Image img = new Image(new ByteArrayInputStream(avatarBytes));
            if (img.isError() || img.getWidth() <= 0 || img.getHeight() <= 0) {
                return null;
            }
            return img;
        } catch (RuntimeException ex) {
            return null;
        }
    }
}
