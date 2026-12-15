package iwish.client.core.presentation;

import javafx.scene.Parent;
import javafx.scene.Scene;

public final class ResponsiveLayout {

    public enum Breakpoint {
        COMPACT("compact"),
        MEDIUM("medium"),
        WIDE("wide");

        private final String styleClass;

        Breakpoint(String styleClass) {
            this.styleClass = styleClass;
        }

        public String getStyleClass() {
            return styleClass;
        }
    }

    public record WindowBounds(double x, double y, double width, double height) {
    }

    public static final double COMPACT_MAX_WIDTH = 1100.0;
    public static final double MEDIUM_MAX_WIDTH = 1500.0;

    public static final double MIN_WINDOW_WIDTH = 800.0;
    public static final double MIN_WINDOW_HEIGHT = 600.0;
    public static final double INITIAL_MIN_WIDTH = 1024.0;
    public static final double INITIAL_MIN_HEIGHT = 640.0;
    public static final double INITIAL_SCREEN_RATIO = 0.75;
    public static final double MAX_CONTENT_WIDTH = 1360.0;

    public static final double SIDEBAR_EXPANDED_WIDTH = 224.0;
    public static final double SIDEBAR_COLLAPSED_WIDTH = 72.0;

    public static final double AVATAR_SMALL = 32.0;
    public static final double AVATAR_MEDIUM = 42.0;
    public static final double AVATAR_LARGE = 64.0;
    public static final double AVATAR_PROFILE = 120.0;

    public static final double FRIEND_CARD_MIN_WIDTH = 240.0;
    public static final double FRIEND_CARD_HEIGHT = 104.0;
    public static final double WISH_CARD_MIN_WIDTH = 260.0;
    public static final double WISH_CARD_HEIGHT = 176.0;
    public static final double GRID_CELL_SPACING = 14.0;

    public static final double BASE_FONT_SIZE_PX = 13.0;
    public static final double CHAT_BUBBLE_MAX_RATIO = 0.70;

    private ResponsiveLayout() {
    }

    public static Breakpoint breakpointForWidth(double width) {
        if (width < COMPACT_MAX_WIDTH) {
            return Breakpoint.COMPACT;
        }
        if (width < MEDIUM_MAX_WIDTH) {
            return Breakpoint.MEDIUM;
        }
        return Breakpoint.WIDE;
    }

    public static boolean shouldCollapseSidebar(double width) {
        return breakpointForWidth(width) == Breakpoint.COMPACT;
    }

    public static WindowBounds computeInitialWindowBounds(double visualMinX,
                                                          double visualMinY,
                                                          double visualWidth,
                                                          double visualHeight) {
        double safeVisualWidth = Math.max(visualWidth, 1.0);
        double safeVisualHeight = Math.max(visualHeight, 1.0);

        double minW = Math.min(INITIAL_MIN_WIDTH, safeVisualWidth);
        double minH = Math.min(INITIAL_MIN_HEIGHT, safeVisualHeight);

        double width = clamp(safeVisualWidth * INITIAL_SCREEN_RATIO, minW, safeVisualWidth);
        double height = clamp(safeVisualHeight * INITIAL_SCREEN_RATIO, minH, safeVisualHeight);

        double x = visualMinX + (safeVisualWidth - width) / 2.0;
        double y = visualMinY + (safeVisualHeight - height) / 2.0;
        return new WindowBounds(x, y, width, height);
    }

    public static int computeGridColumns(double availableWidth, double cardMinWidth, double spacing) {
        if (cardMinWidth <= 0) {
            return 1;
        }
        double effectiveWidth = Math.min(Math.max(availableWidth, cardMinWidth), MAX_CONTENT_WIDTH);
        int columns = (int) Math.floor((effectiveWidth + spacing) / (cardMinWidth + spacing));
        return Math.max(1, columns);
    }

    public static double computeGridCellWidth(double availableWidth, double cardMinWidth, double spacing) {
        double effectiveWidth = Math.min(Math.max(availableWidth, cardMinWidth), MAX_CONTENT_WIDTH);
        int columns = computeGridColumns(effectiveWidth, cardMinWidth, spacing);
        double cellWidth = (effectiveWidth - (spacing * columns) - 8.0) / columns;
        return Math.max(cardMinWidth - 16.0, cellWidth);
    }

    public static void applyResponsiveClass(Parent root, double width) {
        if (root == null || width <= 0) {
            return;
        }
        Breakpoint target = breakpointForWidth(width);
        root.getStyleClass().removeAll(
                Breakpoint.COMPACT.getStyleClass(),
                Breakpoint.MEDIUM.getStyleClass(),
                Breakpoint.WIDE.getStyleClass());
        root.getStyleClass().add(target.getStyleClass());
    }

    public static void bindToScene(Parent root) {
        if (root == null) {
            return;
        }
        root.sceneProperty().addListener((obs, oldScene, newScene) -> attachSceneWidth(root, newScene));
        if (root.getScene() != null) {
            attachSceneWidth(root, root.getScene());
        }
    }

    private static void attachSceneWidth(Parent root, Scene scene) {
        if (scene == null) {
            return;
        }
        applyResponsiveClass(root, scene.getWidth());
        scene.widthProperty().addListener((obs, oldW, newW) -> applyResponsiveClass(root, newW.doubleValue()));
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
