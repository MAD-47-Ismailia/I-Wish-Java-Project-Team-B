package iwish.client.core.presentation;

import javafx.scene.layout.Region;

public final class BrandMark extends Region {

    public BrandMark() {
        this(18.0);
    }

    public BrandMark(double size) {
        getStyleClass().add("brand-mark");
        setSize(size);
    }

    public void setSize(double size) {
        double safeSize = Math.max(12.0, size);
        setMinSize(safeSize, safeSize);
        setPrefSize(safeSize, safeSize);
        setMaxSize(safeSize, safeSize);
    }
}
