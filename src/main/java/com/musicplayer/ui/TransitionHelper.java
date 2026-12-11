package com.musicplayer.ui;

import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.RotateTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

/**
 * Reusable JavaFX animations, view transitions, button micro-interactions,
 * vinyl rotation, and non-blocking toast notifications.
 */
public final class TransitionHelper {

    private TransitionHelper() {
    }

    /**
     * Smoothly switches the visible child in a StackPane using a combined fade + subtle slide.
     */
    public static void switchView(StackPane container, Node nextView) {
        if (container == null || nextView == null) return;
        if (!container.getChildren().contains(nextView)) {
            container.getChildren().add(nextView);
        }
        for (Node child : container.getChildren()) {
            boolean target = child == nextView;
            child.setVisible(target);
            child.setManaged(target);
        }
        nextView.setOpacity(0);
        nextView.setTranslateY(10);

        FadeTransition fade = new FadeTransition(Duration.millis(220), nextView);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        fade.setInterpolator(Interpolator.EASE_OUT);

        TranslateTransition slide = new TranslateTransition(Duration.millis(220), nextView);
        slide.setFromY(10);
        slide.setToY(0);
        slide.setInterpolator(Interpolator.EASE_OUT);

        new ParallelTransition(fade, slide).play();
    }

    /**
     * Slides a right-hand drawer in or out smoothly.
     */
    public static void slideDrawer(Node drawer, boolean show, double width) {
        if (drawer == null) return;
        if (show) {
            drawer.setVisible(true);
            drawer.setManaged(true);
            drawer.setTranslateX(width);
            TranslateTransition tt = new TranslateTransition(Duration.millis(240), drawer);
            tt.setFromX(width);
            tt.setToX(0);
            tt.setInterpolator(Interpolator.EASE_OUT);
            tt.play();
        } else {
            TranslateTransition tt = new TranslateTransition(Duration.millis(210), drawer);
            tt.setFromX(drawer.getTranslateX());
            tt.setToX(width);
            tt.setInterpolator(Interpolator.EASE_IN);
            tt.setOnFinished(e -> {
                drawer.setVisible(false);
                drawer.setManaged(false);
            });
            tt.play();
        }
    }

    /**
     * Plays a crisp scale + fade cross-transition on album art and slide-in on metadata when tracks change.
     */
    public static void animateTrackSwitch(Node artworkNode, Node metadataNode) {
        if (artworkNode != null) {
            artworkNode.setOpacity(0.35);
            artworkNode.setScaleX(0.86);
            artworkNode.setScaleY(0.86);

            FadeTransition fade = new FadeTransition(Duration.millis(260), artworkNode);
            fade.setToValue(1.0);

            ScaleTransition scale = new ScaleTransition(Duration.millis(280), artworkNode);
            scale.setToX(1.0);
            scale.setToY(1.0);
            scale.setInterpolator(Interpolator.EASE_OUT);

            new ParallelTransition(fade, scale).play();
        }
        if (metadataNode != null) {
            metadataNode.setOpacity(0);
            metadataNode.setTranslateX(14);

            FadeTransition fade = new FadeTransition(Duration.millis(240), metadataNode);
            fade.setToValue(1.0);

            TranslateTransition slide = new TranslateTransition(Duration.millis(240), metadataNode);
            slide.setToX(0);
            slide.setInterpolator(Interpolator.EASE_OUT);

            new ParallelTransition(fade, slide).play();
        }
    }

    /**
     * Attaches hover and press scale feedback to transport & action buttons.
     */
    public static void attachButtonFeedback(ButtonBase button) {
        if (button == null) return;
        button.setOnMouseEntered(e -> playScale(button, 1.07, 110));
        button.setOnMouseExited(e -> playScale(button, 1.0, 110));
        button.setOnMousePressed(e -> playScale(button, 0.92, 80));
        button.setOnMouseReleased(e -> playScale(button, button.isHover() ? 1.07 : 1.0, 90));
    }

    private static void playScale(Node node, double scale, double millis) {
        ScaleTransition st = new ScaleTransition(Duration.millis(millis), node);
        st.setToX(scale);
        st.setToY(scale);
        st.setInterpolator(Interpolator.EASE_OUT);
        st.play();
    }

    /**
     * Creates a smooth, continuous vinyl rotation animation.
     */
    public static RotateTransition createVinylRotation(Node target) {
        RotateTransition rt = new RotateTransition(Duration.seconds(12), target);
        rt.setFromAngle(0);
        rt.setByAngle(360);
        rt.setCycleCount(Animation.INDEFINITE);
        rt.setInterpolator(Interpolator.LINEAR);
        return rt;
    }

    /**
     * Displays a non-blocking toast notification inside a top-level StackPane overlay.
     */
    public static void showToast(StackPane overlayHost, String message, boolean isError) {
        if (overlayHost == null || message == null || message.isBlank()) return;

        HBox toast = new HBox(8);
        toast.setAlignment(Pos.CENTER);
        toast.setMaxWidth(460);
        toast.setMaxHeight(42);
        toast.setPadding(new Insets(10, 18, 10, 18));
        toast.getStyleClass().addAll("toast-banner", isError ? "toast-error" : "toast-info");

        Label label = new Label(message);
        label.setWrapText(true);
        label.getStyleClass().add("toast-text");
        toast.getChildren().add(label);

        StackPane.setAlignment(toast, Pos.TOP_CENTER);
        StackPane.setMargin(toast, new Insets(18, 20, 0, 20));
        toast.setMouseTransparent(true);
        toast.setOpacity(0);
        toast.setTranslateY(-14);

        overlayHost.getChildren().add(toast);

        FadeTransition fadeIn = new FadeTransition(Duration.millis(200), toast);
        fadeIn.setToValue(1.0);
        TranslateTransition slideIn = new TranslateTransition(Duration.millis(200), toast);
        slideIn.setToY(0);

        PauseTransition hold = new PauseTransition(Duration.seconds(isError ? 4.0 : 2.4));

        FadeTransition fadeOut = new FadeTransition(Duration.millis(260), toast);
        fadeOut.setToValue(0.0);
        TranslateTransition slideOut = new TranslateTransition(Duration.millis(260), toast);
        slideOut.setToY(-10);

        SequentialTransition seq = new SequentialTransition(
                new ParallelTransition(fadeIn, slideIn),
                hold,
                new ParallelTransition(fadeOut, slideOut)
        );
        seq.setOnFinished(e -> overlayHost.getChildren().remove(toast));
        seq.play();
    }
}
