package iwish.client.core.presentation;

import animatefx.animation.FadeIn;
import animatefx.animation.FadeInUp;
import animatefx.animation.Pulse;
import animatefx.animation.Shake;
import animatefx.animation.ZoomIn;
import iwish.client.core.presentation.background.ConfettiBurst;
import java.util.List;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.Pane;
import javafx.util.Duration;


public final class Motion {

    private static final String SCALE_TRANSITION_KEY = "iwish.motion.scale";
    private static volatile boolean enabled = true;

    private Motion() {
    }

    public static void setEnabled(boolean animationsEnabled) {
        enabled = animationsEnabled;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    
    public static void enterCard(Node node) {
        if (!enabled || node == null) {
            return;
        }
        new FadeInUp(node).setSpeed(1.35).play();
    }

  
    public static void zoomIn(Node node) {
        if (!enabled || node == null) {
            return;
        }
        new ZoomIn(node).setSpeed(1.3).play();
    }

 
    public static void staggerIn(List<? extends Node> nodes, double delayStepMs) {
        if (!enabled || nodes == null) {
            return;
        }
        for (int i = 0; i < nodes.size(); i++) {
            Node item = nodes.get(i);
            if (item == null) {
                continue;
            }
            FadeInUp anim = new FadeInUp(item);
            anim.setSpeed(1.6);
            anim.setDelay(Duration.millis(i * delayStepMs));
            anim.play();
        }
    }


    public static void shake(Node node) {
        if (!enabled || node == null) {
            return;
        }
        new Shake(node).setSpeed(1.3).play();
    }

    public static void pulse(Node node) {
        if (!enabled || node == null) {
            return;
        }
        new Pulse(node).setSpeed(1.25).play();
    }

 
    public static void fadeIn(Node node) {
        if (!enabled || node == null) {
            return;
        }
        new FadeIn(node).setSpeed(1.8).play();
    }

    public static void attachButtonEffects(ButtonBase button) {
        if (button == null) {
            return;
        }
        button.hoverProperty().addListener((obs, o, hovered) -> {
            if (!enabled || button.isDisabled()) {
                stopScaleTransition(button);
                button.setScaleX(1.0);
                button.setScaleY(1.0);
                return;
            }
            scaleTo(button, Boolean.TRUE.equals(hovered) ? 1.025 : 1.0, 120);
        });

        button.pressedProperty().addListener((obs, o, pressed) -> {
            if (!enabled || button.isDisabled()) {
                return;
            }
            if (Boolean.TRUE.equals(pressed)) {
                scaleTo(button, 1.0, 70);
            } else {
                scaleTo(button, button.isHover() ? 1.025 : 1.0, 100);
            }
        });
    }

 
    public static void animateProgress(ProgressBar bar, double targetProgress) {
        if (bar == null) {
            return;
        }
        double clamped = Math.max(0.0, Math.min(1.0, targetProgress));
        if (!enabled) {
            bar.setProgress(clamped);
            return;
        }
        bar.setProgress(0.0);
        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(bar.progressProperty(), 0.0)),
                new KeyFrame(Duration.millis(450), new KeyValue(bar.progressProperty(), clamped)));
        timeline.play();
    }

 
    public static Animation startGiftFloat(Node giftNode, double baseScale) {
        if (giftNode == null) {
            return null;
        }
        giftNode.setScaleX(baseScale);
        giftNode.setScaleY(baseScale);
        if (!enabled) {
            return null;
        }
        TranslateTransition bob = new TranslateTransition(Duration.millis(2100), giftNode);
        bob.setFromY(-4.0);
        bob.setToY(4.0);
        bob.setAutoReverse(true);
        bob.setCycleCount(Animation.INDEFINITE);

        ScaleTransition pulse = new ScaleTransition(Duration.millis(2100), giftNode);
        pulse.setFromX(baseScale);
        pulse.setFromY(baseScale);
        pulse.setToX(baseScale * 1.05);
        pulse.setToY(baseScale * 1.05);
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Animation.INDEFINITE);

        ParallelTransition combo = new ParallelTransition(bob, pulse);
        combo.play();
        return combo;
    }

  
    public static void swapPasswordNodes(boolean showPlain, Node masked, Node plain) {
        if (masked == null || plain == null) {
            return;
        }
        Node incoming = showPlain ? plain : masked;
        Node outgoing = showPlain ? masked : plain;

        outgoing.setVisible(false);
        outgoing.setManaged(false);
        incoming.setManaged(true);
        incoming.setVisible(true);

        if (enabled) {
            incoming.setOpacity(0.0);
            FadeTransition ft = new FadeTransition(Duration.millis(150), incoming);
            ft.setFromValue(0.0);
            ft.setToValue(1.0);
            ft.play();
        } else {
            incoming.setOpacity(1.0);
        }
    }


    public static void playScreenTransition(Node node) {
        if (!enabled || node == null) {
            return;
        }
        node.setOpacity(0.0);
        node.setTranslateY(12.0);
        FadeTransition fade = new FadeTransition(Duration.millis(280), node);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        TranslateTransition slide = new TranslateTransition(Duration.millis(280), node);
        slide.setFromY(12.0);
        slide.setToY(0.0);
        new ParallelTransition(fade, slide).play();
    }

  
    public static void confettiBurst(Pane overlay) {
        if (!enabled || overlay == null) {
            return;
        }
        ConfettiBurst.play(overlay);
    }

    private static void scaleTo(Node node, double scale, double millis) {
        stopScaleTransition(node);
        ScaleTransition st = new ScaleTransition(Duration.millis(millis), node);
        st.setToX(scale);
        st.setToY(scale);
        node.getProperties().put(SCALE_TRANSITION_KEY, st);
        st.play();
    }

    private static void stopScaleTransition(Node node) {
        Object existing = node.getProperties().get(SCALE_TRANSITION_KEY);
        if (existing instanceof ScaleTransition transition) {
            transition.stop();
        }
    }
}
