package iwish.client.core.presentation.background;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javafx.animation.AnimationTimer;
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
import javafx.stage.Stage;
import javafx.stage.Window;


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
            Color.web("#FF6B81"),
            Color.web("#D94B6E"),
            Color.web("#9B72CF"),
            Color.web("#4EA8DE"),
            Color.web("#52B788"),
            Color.web("#F4A261")
    };

    private static final Color[] LIGHT_GRADIENT_A = {
            Color.web("#FFF2F4"), Color.web("#F8F9FA"), Color.web("#F4EEFF")
    };
    private static final Color[] LIGHT_GRADIENT_B = {
            Color.web("#FFEAF0"), Color.web("#F5F6FA"), Color.web("#FFF5ED")
    };

    private static final Color[] DARK_GRADIENT_A = {
            Color.web("#141620"), Color.web("#1A1727"), Color.web("#131823")
    };
    private static final Color[] DARK_GRADIENT_B = {
            Color.web("#1E1622"), Color.web("#151926"), Color.web("#181523")
    };

    private final Random random = new Random();
    private final Pane canvasLayer = new Pane();
    private final List<BalloonSprite> balloons = new ArrayList<>();
    private final List<SparkleSprite> sparkles = new ArrayList<>();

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
        setMouseTransparent(true);
        setPickOnBounds(false);
        canvasLayer.setMouseTransparent(true);
        canvasLayer.setPickOnBounds(false);
        getChildren().add(canvasLayer);

        widthProperty().addListener((obs, o, n) -> seedPositionsIfNeeded());
        heightProperty().addListener((obs, o, n) -> seedPositionsIfNeeded());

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
        applyPaletteToBalloons();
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

        int balloonCount = intensity == Intensity.FULL ? 16 : 12;
        int sparkleCount = intensity == Intensity.FULL ? 22 : 12;

        double w = Math.max(getWidth(), 960.0);
        double h = Math.max(getHeight(), 700.0);

        for (int i = 0; i < sparkleCount; i++) {
            SparkleSprite sparkle = new SparkleSprite(w, h, intensity, random);
            sparkles.add(sparkle);
            canvasLayer.getChildren().add(sparkle.node);
        }

        for (int i = 0; i < balloonCount; i++) {
            BalloonSprite balloon = new BalloonSprite(w, h, intensity, darkTheme, random);
            balloons.add(balloon);
            canvasLayer.getChildren().add(balloon.group);
        }
    }

    private void seedPositionsIfNeeded() {
        double w = getWidth();
        double h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        for (BalloonSprite balloon : balloons) {
            if (!balloon.positioned) {
                balloon.reset(w, h, true, intensity, darkTheme, random);
            }
        }
        for (SparkleSprite sparkle : sparkles) {
            if (!sparkle.positioned) {
                sparkle.reset(w, h, true, intensity, random);
            }
        }
    }

    private void applyPaletteToBalloons() {
        Color[] palette = darkTheme ? DARK_BALLOON_PALETTE : LIGHT_BALLOON_PALETTE;
        for (int i = 0; i < balloons.size(); i++) {
            Color c = palette[i % palette.length];
            balloons.get(i).setColor(c);
        }
        for (SparkleSprite sparkle : sparkles) {
            sparkle.setColor(darkTheme ? Color.web("#FF8FA3") : Color.web("#FF6B81"));
        }
    }

    private void stepSprites(double dt) {
        double w = Math.max(getWidth(), 960.0);
        double h = Math.max(getHeight(), 700.0);

        for (SparkleSprite s : sparkles) {
            s.age += dt;
            s.y += s.speedY * dt;
            s.x = s.baseX + Math.sin(s.age * s.swayFreq + s.phase) * 14.0;
            if (s.y > h + 20) {
                s.reset(w, h, false, intensity, random);
            }
            s.node.setTranslateX(s.x);
            s.node.setTranslateY(s.y);
        }

        for (BalloonSprite b : balloons) {
            b.age += dt;
            b.y += b.speedY * dt;
            double sway = Math.sin(b.age * b.swayFreq + b.phase) * b.swayAmp;
            b.group.setTranslateX(b.baseX + sway);
            b.group.setTranslateY(b.y);
            b.group.setRotate(Math.cos(b.age * b.swayFreq + b.phase) * 6.5);
            if (b.y > h + 110) {
                b.reset(w, h, false, intensity, darkTheme, random);
            }
        }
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

        private double baseX;
        private double y;
        private double speedY;
        private double swayAmp;
        private double swayFreq;
        private double phase;
        private double age;
        private boolean positioned;

        private BalloonSprite(double width, double height, Intensity intensity, boolean dark, Random random) {
            Ellipse highlight = new Ellipse(-6, -7, 4, 7);
            highlight.setFill(Color.rgb(255, 255, 255, 0.35));

            string.setFill(Color.TRANSPARENT);
            string.setStroke(Color.rgb(130, 138, 156, 0.45));
            string.setStrokeWidth(1.2);

            group.getChildren().addAll(string, knot, body, highlight);
            group.setCache(true);
            group.setCacheHint(CacheHint.SPEED);
            reset(width, height, true, intensity, dark, random);
        }

        private void setColor(Color color) {
            body.setFill(color);
            knot.setFill(color.darker());
        }

        private void reset(double width, double height, boolean scatterY,
                           Intensity intensity, boolean dark, Random random) {
            double scale = 0.45 + random.nextDouble() * 0.55;
            group.setScaleX(scale);
            group.setScaleY(scale);

            // Smaller balloons move slower and appear fainter to create depth.
            double baseSpeed = intensity == Intensity.FULL ? 24.0 : 16.0;
            this.speedY = (baseSpeed + random.nextDouble() * 14.0) * (0.55 + 0.55 * scale);
            double maxOpacity = intensity == Intensity.FULL ? 0.44 : 0.24;
            double minOpacity = intensity == Intensity.FULL ? 0.16 : 0.09;
            group.setOpacity(minOpacity + (maxOpacity - minOpacity) * scale);

            Color[] palette = dark ? DARK_BALLOON_PALETTE : LIGHT_BALLOON_PALETTE;
            setColor(palette[random.nextInt(palette.length)]);

            this.baseX = 24.0 + random.nextDouble() * Math.max(width - 48.0, 200.0);
            this.y = scatterY ? random.nextDouble() * height : -90.0 - random.nextDouble() * 60.0;
            this.swayAmp = 10.0 + random.nextDouble() * 16.0;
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

        private SparkleSprite(double width, double height, Intensity intensity, Random random) {
            node.setRadius(2.0 + random.nextDouble() * 2.5);
            node.setFill(Color.web("#FF6B81"));
            node.setCache(true);
            node.setCacheHint(CacheHint.SPEED);
            reset(width, height, true, intensity, random);
        }

        private void setColor(Color color) {
            node.setFill(color);
        }

        private void reset(double width, double height, boolean scatterY, Intensity intensity, Random random) {
            this.baseX = random.nextDouble() * Math.max(width, 300.0);
            this.x = baseX;
            this.y = scatterY ? random.nextDouble() * height : -16.0;
            this.speedY = (intensity == Intensity.FULL ? 16.0 : 10.0) + random.nextDouble() * 12.0;
            this.swayFreq = 0.6 + random.nextDouble() * 0.9;
            this.phase = random.nextDouble() * Math.PI * 2.0;
            this.age = 0.0;
            this.positioned = width > 0 && height > 0;
            node.setOpacity(intensity == Intensity.FULL ? 0.35 : 0.20);
            node.setTranslateX(x);
            node.setTranslateY(y);
        }
    }
}
