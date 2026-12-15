package iwish.client.core.presentation.background;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javafx.animation.AnimationTimer;
import javafx.animation.PauseTransition;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.scene.CacheHint;
import javafx.scene.Group;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.QuadCurve;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

public final class AnimatedBackground extends StackPane {

    public enum Intensity {
        FULL,
        LIGHT,
        OFF
    }

    private static final Color[] LIGHT_BALLOON_PALETTE = {
            Color.web("#FF6B81"),
            Color.web("#FF94A4"),
            Color.web("#FFB3A7"),
            Color.web("#A88BEB"),
            Color.web("#6FCF97"),
            Color.web("#74C0FC")
    };

    private static final Color[] DARK_BALLOON_PALETTE = {
            Color.web("#D9536F"),
            Color.web("#B44B6E"),
            Color.web("#7B5FB8"),
            Color.web("#3C7DA6"),
            Color.web("#3D8B68"),
            Color.web("#B97B48")
    };

    private static final Color[] LIGHT_GRADIENT_A = {
            Color.web("#FFF0F3"), Color.web("#F8F9FA"), Color.web("#F3ECFF")
    };
    private static final Color[] LIGHT_GRADIENT_B = {
            Color.web("#FFE5EC"), Color.web("#F5F6FA"), Color.web("#FFF2E8")
    };

    private static final Color[] DARK_GRADIENT_A = {
            Color.web("#11141C"), Color.web("#161A26"), Color.web("#131823")
    };
    private static final Color[] DARK_GRADIENT_B = {
            Color.web("#1A1522"), Color.web("#141925"), Color.web("#171422")
    };

    private static final double RESIZE_DEBOUNCE_MS = 120.0;
    private static final double REFERENCE_AREA = 1280.0 * 720.0;

    private final Random random = new Random();
    private final Pane canvasLayer = new Pane();
    private final Rectangle clipRect = new Rectangle();
    private final List<BalloonSprite> balloons = new ArrayList<>();
    private final List<SparkleSprite> sparkles = new ArrayList<>();
    private final PauseTransition resizeDebounce = new PauseTransition(Duration.millis(RESIZE_DEBOUNCE_MS));

    private Intensity intensity = Intensity.LIGHT;
    private boolean darkTheme;
    private boolean running;
    private boolean windowVisible = true;
    private boolean windowIconified;

    private Window boundWindow;
    private ChangeListener<Boolean> showingListener;
    private ChangeListener<Boolean> iconifiedListener;

    private final AnimationTimer timer = new AnimationTimer() {
        private long lastNs;
        private long lastGradientUpdateNs;

        @Override
        public void handle(long now) {
            if (lastNs == 0L) {
                lastNs = now;
                lastGradientUpdateNs = now;
                return;
            }
            double dt = Math.min((now - lastNs) / 1_000_000_000.0, 0.05);
            lastNs = now;

            if (now - lastGradientUpdateNs >= 55_000_000L) {
                updateGradient(now / 1_000_000_000.0);
                lastGradientUpdateNs = now;
            }
            stepSprites(dt);
        }

        @Override
        public void stop() {
            super.stop();
            lastNs = 0L;
        }
    };

    public AnimatedBackground() {
        setMinSize(0, 0);
        setPrefSize(0, 0);
        setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        setMouseTransparent(true);
        setPickOnBounds(false);

        canvasLayer.setMinSize(0, 0);
        canvasLayer.setMouseTransparent(true);
        canvasLayer.setPickOnBounds(false);
        clipRect.widthProperty().bind(widthProperty());
        clipRect.heightProperty().bind(heightProperty());
        setClip(clipRect);
        getChildren().add(canvasLayer);

        resizeDebounce.setOnFinished(event -> handleResizeBounds());
        widthProperty().addListener((obs, o, n) -> onViewportResized());
        heightProperty().addListener((obs, o, n) -> onViewportResized());

        sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                unbindWindow();
                stop();
            } else {
                newScene.windowProperty().addListener((wObs, oldWin, newWin) -> bindWindow(newWin));
                bindWindow(newScene.getWindow());
            }
        });

        applyStaticBackground();
    }

    public void setIntensity(Intensity intensity) {
        Intensity target = intensity != null ? intensity : Intensity.OFF;
        if (this.intensity == target) {
            if (target != Intensity.OFF && !running) {
                start();
            }
            return;
        }
        this.intensity = target;
        rebuildSprites();
        if (target == Intensity.OFF) {
            stop();
            applyStaticBackground();
        } else {
            start();
        }
    }

    public Intensity getIntensity() {
        return intensity;
    }

    public void setDarkTheme(boolean darkTheme) {
        if (this.darkTheme == darkTheme) {
            return;
        }
        this.darkTheme = darkTheme;
        applyThemeAndAreaToSprites();
        if (intensity == Intensity.OFF || !running) {
            applyStaticBackground();
        }
    }

    public void start() {
        if (intensity == Intensity.OFF) {
            applyStaticBackground();
            return;
        }
        if (balloons.isEmpty() && sparkles.isEmpty()) {
            rebuildSprites();
        }
        running = true;
        updateTimerState();
    }

    public void stop() {
        running = false;
        timer.stop();
        resizeDebounce.stop();
    }

    private void onViewportResized() {
        seedPositionsIfNeeded();
        if (!balloons.isEmpty() || !sparkles.isEmpty()) {
            resizeDebounce.playFromStart();
        }
    }

    private void handleResizeBounds() {
        double w = getWidth();
        double h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        applyThemeAndAreaToSprites();
        for (BalloonSprite balloon : balloons) {
            balloon.clampToBounds(w, h, areaSizeScale(w, h), random);
        }
        for (SparkleSprite sparkle : sparkles) {
            sparkle.clampToBounds(w, h, random);
        }
    }

    private void updateTimerState() {
        if (running && intensity != Intensity.OFF && windowVisible && !windowIconified) {
            timer.start();
        } else {
            timer.stop();
        }
    }

    private void bindWindow(Window window) {
        unbindWindow();
        if (window == null) {
            return;
        }
        boundWindow = window;
        windowVisible = window.isShowing();
        showingListener = (obs, o, showing) -> {
            windowVisible = Boolean.TRUE.equals(showing);
            updateTimerState();
        };
        window.showingProperty().addListener(showingListener);

        if (window instanceof Stage stage) {
            windowIconified = stage.isIconified();
            iconifiedListener = (obs, o, iconified) -> {
                windowIconified = Boolean.TRUE.equals(iconified);
                updateTimerState();
            };
            stage.iconifiedProperty().addListener(iconifiedListener);
        }
        updateTimerState();
    }

    private void unbindWindow() {
        if (boundWindow != null && showingListener != null) {
            boundWindow.showingProperty().removeListener(showingListener);
        }
        if (boundWindow instanceof Stage stage && iconifiedListener != null) {
            stage.iconifiedProperty().removeListener(iconifiedListener);
        }
        boundWindow = null;
        showingListener = null;
        iconifiedListener = null;
    }

    private void rebuildSprites() {
        canvasLayer.getChildren().clear();
        balloons.clear();
        sparkles.clear();

        if (intensity == Intensity.OFF) {
            return;
        }

        int maxBalloons = intensity == Intensity.FULL ? 18 : 12;
        int maxSparkles = intensity == Intensity.FULL ? 24 : 14;

        double w = effectiveWidth();
        double h = effectiveHeight();

        for (int i = 0; i < maxSparkles; i++) {
            SparkleSprite sparkle = new SparkleSprite(w, h, intensity, darkTheme, random);
            sparkles.add(sparkle);
            canvasLayer.getChildren().add(sparkle.node);
        }

        for (int i = 0; i < maxBalloons; i++) {
            BalloonSprite balloon = new BalloonSprite(w, h, intensity, darkTheme, areaSizeScale(w, h), random);
            balloons.add(balloon);
            canvasLayer.getChildren().add(balloon.group);
        }
        applyThemeAndAreaToSprites();
    }

    private void seedPositionsIfNeeded() {
        double w = getWidth();
        double h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        double sizeScale = areaSizeScale(w, h);
        for (BalloonSprite balloon : balloons) {
            if (!balloon.positioned) {
                balloon.reset(w, h, true, intensity, darkTheme, sizeScale, random);
            }
        }
        for (SparkleSprite sparkle : sparkles) {
            if (!sparkle.positioned) {
                sparkle.reset(w, h, true, intensity, darkTheme, random);
            }
        }
        applyThemeAndAreaToSprites();
    }

    private void applyThemeAndAreaToSprites() {
        double w = effectiveWidth();
        double h = effectiveHeight();
        double areaRatio = Math.max(0.50, Math.min(1.15, (w * h) / REFERENCE_AREA));

        int baseLimit = intensity == Intensity.FULL ? balloons.size() : Math.min(12, balloons.size());
        int themeLimit = darkTheme ? Math.max(6, (baseLimit * 2) / 3) : baseLimit;
        int visibleLimit = Math.max(6, (int) Math.round(themeLimit * areaRatio));

        Color[] palette = darkTheme ? DARK_BALLOON_PALETTE : LIGHT_BALLOON_PALETTE;
        for (int i = 0; i < balloons.size(); i++) {
            BalloonSprite balloon = balloons.get(i);
            balloon.setColor(palette[i % palette.length]);
            balloon.group.setVisible(i < visibleLimit);
            balloon.applyThemeOpacity(intensity, darkTheme);
        }

        int sparkleLimit = Math.max(6, (int) Math.round(sparkles.size() * areaRatio));
        Color sparkleColor = darkTheme ? Color.web("#D96B84") : Color.web("#FF6B81");
        for (int i = 0; i < sparkles.size(); i++) {
            SparkleSprite sparkle = sparkles.get(i);
            sparkle.setColor(sparkleColor);
            sparkle.node.setVisible(i < sparkleLimit);
            sparkle.applyThemeOpacity(intensity, darkTheme);
        }
    }

    private void stepSprites(double dt) {
        double w = effectiveWidth();
        double h = effectiveHeight();
        double sizeScale = areaSizeScale(w, h);

        for (SparkleSprite s : sparkles) {
            if (!s.node.isVisible()) {
                continue;
            }
            s.age += dt;
            s.y += s.speedY * dt;
            s.x = s.baseX + Math.sin(s.age * s.swayFreq + s.phase) * 14.0;
            if (s.y > h + 20) {
                s.reset(w, h, false, intensity, darkTheme, random);
            }
            s.node.setTranslateX(s.x);
            s.node.setTranslateY(s.y);
        }

        for (BalloonSprite b : balloons) {
            if (!b.group.isVisible()) {
                continue;
            }
            b.age += dt;
            b.y += b.speedY * dt;
            double sway = Math.sin(b.age * b.swayFreq + b.phase) * b.swayAmp;
            b.group.setTranslateX(b.baseX + sway);
            b.group.setTranslateY(b.y);
            b.group.setRotate(Math.cos(b.age * b.swayFreq + b.phase) * 6.5);
            if (b.y > h + 95) {
                b.reset(w, h, false, intensity, darkTheme, sizeScale, random);
            }
        }
    }

    private double effectiveWidth() {
        return getWidth() > 0 ? getWidth() : 800.0;
    }

    private double effectiveHeight() {
        return getHeight() > 0 ? getHeight() : 600.0;
    }

    private static double areaSizeScale(double w, double h) {
        double ratio = Math.sqrt((w * h) / REFERENCE_AREA);
        return Math.max(0.75, Math.min(1.12, ratio));
    }

    private void updateGradient(double timeSeconds) {
        double wave = (Math.sin(timeSeconds * 0.45) + 1.0) * 0.5;
        Color[] startSet = darkTheme ? DARK_GRADIENT_A : LIGHT_GRADIENT_A;
        Color[] endSet = darkTheme ? DARK_GRADIENT_B : LIGHT_GRADIENT_B;

        Color c0 = startSet[0].interpolate(endSet[0], wave);
        Color c1 = startSet[1].interpolate(endSet[1], wave);
        Color c2 = startSet[2].interpolate(endSet[2], wave);

        LinearGradient gradient = new LinearGradient(
                0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, c0),
                new Stop(0.5, c1),
                new Stop(1.0, c2));
        setBackground(new Background(new BackgroundFill(gradient, CornerRadii.EMPTY, Insets.EMPTY)));
    }

    private void applyStaticBackground() {
        Color[] colors = darkTheme ? DARK_GRADIENT_A : LIGHT_GRADIENT_A;
        LinearGradient gradient = new LinearGradient(
                0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, colors[0]),
                new Stop(0.5, colors[1]),
                new Stop(1.0, colors[2]));
        setBackground(new Background(new BackgroundFill(gradient, CornerRadii.EMPTY, Insets.EMPTY)));
    }

    private static final class BalloonSprite {
        private final Group group = new Group();
        private final Ellipse body = new Ellipse(0, 0, 18, 22);
        private final Polygon knot = new Polygon(-3, 22, 3, 22, 0, 26);
        private final QuadCurve string = new QuadCurve(0, 26, 5, 42, -2, 60);

        private double baseScale = 1.0;
        private double baseX;
        private double y;
        private double speedY;
        private double swayAmp;
        private double swayFreq;
        private double phase;
        private double age;
        private boolean positioned;

        private BalloonSprite(double width,
                              double height,
                              Intensity intensity,
                              boolean dark,
                              double areaScale,
                              Random random) {
            Ellipse highlight = new Ellipse(-6, -7, 4, 7);
            highlight.setFill(Color.rgb(255, 255, 255, 0.25));

            string.setFill(Color.TRANSPARENT);
            string.setStroke(Color.rgb(130, 138, 156, 0.35));
            string.setStrokeWidth(1.2);

            group.getChildren().addAll(string, knot, body, highlight);
            group.setCache(true);
            group.setCacheHint(CacheHint.SPEED);
            reset(width, height, true, intensity, dark, areaScale, random);
        }

        private void setColor(Color color) {
            body.setFill(color);
            knot.setFill(color.darker());
        }

        private void applyThemeOpacity(Intensity intensity, boolean dark) {
            double maxOpacity = intensity == Intensity.FULL ? (dark ? 0.30 : 0.48) : (dark ? 0.16 : 0.28);
            double minOpacity = intensity == Intensity.FULL ? (dark ? 0.12 : 0.20) : (dark ? 0.08 : 0.12);
            group.setOpacity(minOpacity + (maxOpacity - minOpacity) * baseScale);
        }

        private void clampToBounds(double width, double height, double areaScale, Random random) {
            double margin = Math.min(28.0, width * 0.06);
            double usableW = Math.max(width - margin * 2.0, 40.0);
            if (baseX < margin || baseX > margin + usableW) {
                baseX = pickVisibleX(width, margin, usableW, random);
            }
            if (y > height + 95.0) {
                y = random.nextDouble() * height;
            }
            group.setScaleX(baseScale * areaScale);
            group.setScaleY(baseScale * areaScale);
            group.setTranslateX(baseX);
            group.setTranslateY(y);
        }

        private static double pickVisibleX(double width, double margin, double usableW, Random random) {
            if (random.nextDouble() < 0.45 && width > 240.0) {
                double lane = Math.min(120.0, width * 0.16);
                return random.nextBoolean()
                        ? margin + random.nextDouble() * lane
                        : (width - margin - lane) + random.nextDouble() * lane;
            }
            return margin + random.nextDouble() * usableW;
        }

        private void reset(double width,
                           double height,
                           boolean scatterY,
                           Intensity intensity,
                           boolean dark,
                           double areaScale,
                           Random random) {
            this.baseScale = 0.50 + random.nextDouble() * 0.50;
            group.setScaleX(baseScale * areaScale);
            group.setScaleY(baseScale * areaScale);

            double baseSpeed = intensity == Intensity.FULL ? 24.0 : 16.0;
            this.speedY = (baseSpeed + random.nextDouble() * 14.0) * (0.55 + 0.55 * baseScale);
            applyThemeOpacity(intensity, dark);

            Color[] palette = dark ? DARK_BALLOON_PALETTE : LIGHT_BALLOON_PALETTE;
            setColor(palette[random.nextInt(palette.length)]);

            double margin = Math.min(28.0, width * 0.06);
            double usableW = Math.max(width - margin * 2.0, 40.0);
            this.baseX = pickVisibleX(width, margin, usableW, random);
            this.y = scatterY ? random.nextDouble() * Math.max(height, 120.0) : -85.0 - random.nextDouble() * 55.0;
            this.swayAmp = 8.0 + random.nextDouble() * 14.0;
            this.swayFreq = 0.7 + random.nextDouble() * 0.8;
            this.phase = random.nextDouble() * Math.PI * 2.0;
            this.age = 0.0;
            this.positioned = width > 0 && height > 0;
            group.setTranslateX(baseX);
            group.setTranslateY(y);
        }
    }

    private static final class SparkleSprite {
        private final Circle node = new Circle();
        private double baseX;
        private double x;
        private double y;
        private double speedY;
        private double swayFreq;
        private double phase;
        private double age;
        private boolean positioned;

        private SparkleSprite(double width, double height, Intensity intensity, boolean dark, Random random) {
            node.setRadius(2.0 + random.nextDouble() * 2.5);
            node.setFill(dark ? Color.web("#D96B84") : Color.web("#FF6B81"));
            node.setCache(true);
            node.setCacheHint(CacheHint.SPEED);
            reset(width, height, true, intensity, dark, random);
        }

        private void setColor(Color color) {
            node.setFill(color);
        }

        private void applyThemeOpacity(Intensity intensity, boolean dark) {
            double base = intensity == Intensity.FULL ? 0.36 : 0.22;
            node.setOpacity(dark ? base * 0.65 : base);
        }

        private void clampToBounds(double width, double height, Random random) {
            if (baseX > width) {
                baseX = random.nextDouble() * Math.max(width, 60.0);
                x = baseX;
            }
            if (y > height + 20.0) {
                y = random.nextDouble() * height;
            }
            node.setTranslateX(x);
            node.setTranslateY(y);
        }

        private void reset(double width,
                           double height,
                           boolean scatterY,
                           Intensity intensity,
                           boolean dark,
                           Random random) {
            this.baseX = random.nextDouble() * Math.max(width, 60.0);
            this.x = baseX;
            this.y = scatterY ? random.nextDouble() * Math.max(height, 120.0) : -16.0;
            this.speedY = (intensity == Intensity.FULL ? 16.0 : 10.0) + random.nextDouble() * 12.0;
            this.swayFreq = 0.6 + random.nextDouble() * 0.9;
            this.phase = random.nextDouble() * Math.PI * 2.0;
            this.age = 0.0;
            this.positioned = width > 0 && height > 0;
            applyThemeOpacity(intensity, dark);
            node.setTranslateX(x);
            node.setTranslateY(y);
        }
    }
}
