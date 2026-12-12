package iwish.client.core.presentation.background;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import javafx.animation.AnimationTimer;
import javafx.scene.CacheHint;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;


public final class ConfettiBurst {

    private static final Color[] COLORS = {
            Color.web("#FF6B81"),
            Color.web("#FFD166"),
            Color.web("#06D6A0"),
            Color.web("#74C0FC"),
            Color.web("#A88BEB"),
            Color.web("#FF9F68")
    };

    private ConfettiBurst() {
    }

    public static void play(Pane overlay) {
        if (overlay == null) {
            return;
        }
        double width = overlay.getWidth() > 0 ? overlay.getWidth() : 900.0;
        double height = overlay.getHeight() > 0 ? overlay.getHeight() : 650.0;
        double originX = width * 0.5;
        double originY = height * 0.35;

        Random random = new Random();
        List<Particle> particles = new ArrayList<>();
        for (int i = 0; i < 48; i++) {
            Node shape;
            Color color = COLORS[i % COLORS.length];
            if (i % 3 == 0) {
                Circle c = new Circle(4 + random.nextDouble() * 3, color);
                shape = c;
            } else {
                Rectangle r = new Rectangle(7 + random.nextDouble() * 5, 4 + random.nextDouble() * 4, color);
                r.setArcWidth(2);
                r.setArcHeight(2);
                shape = r;
            }
            shape.setManaged(false);
            shape.setCache(true);
            shape.setCacheHint(CacheHint.SPEED);
            shape.setTranslateX(originX);
            shape.setTranslateY(originY);

            double angle = -Math.PI + random.nextDouble() * Math.PI * 2.0;
            double speed = 180.0 + random.nextDouble() * 280.0;
            particles.add(new Particle(
                    shape,
                    originX,
                    originY,
                    Math.cos(angle) * speed,
                    Math.sin(angle) * speed - 140.0,
                    (random.nextDouble() - 0.5) * 420.0));
            overlay.getChildren().add(shape);
        }

        AnimationTimer timer = new AnimationTimer() {
            private long startNs;
            private long lastNs;

            @Override
            public void handle(long now) {
                if (startNs == 0L) {
                    startNs = now;
                    lastNs = now;
                    return;
                }
                double elapsed = (now - startNs) / 1_000_000_000.0;
                double dt = Math.min((now - lastNs) / 1_000_000_000.0, 0.05);
                lastNs = now;

                if (elapsed >= 1.6) {
                    for (Particle p : particles) {
                        overlay.getChildren().remove(p.node);
                    }
                    stop();
                    return;
                }

                double alpha = elapsed < 1.0 ? 1.0 : Math.max(0.0, 1.0 - (elapsed - 1.0) / 0.6);
                for (Particle p : particles) {
                    p.vy += 560.0 * dt;
                    p.x += p.vx * dt;
                    p.y += p.vy * dt;
                    p.rot += p.rotSpeed * dt;
                    p.node.setTranslateX(p.x);
                    p.node.setTranslateY(p.y);
                    p.node.setRotate(p.rot);
                    p.node.setOpacity(alpha);
                }
            }
        };
        timer.start();
    }

    private static final class Particle {
        private final Node node;
        private double x;
        private double y;
        private double vx;
        private double vy;
        private double rot;
        private final double rotSpeed;

        private Particle(Node node, double x, double y, double vx, double vy, double rotSpeed) {
            this.node = node;
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.rotSpeed = rotSpeed;
        }
    }
}
