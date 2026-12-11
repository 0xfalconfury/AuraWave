package com.musicplayer.ui;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;

/**
 * 60fps JavaFX Canvas frequency bar visualizer with smooth decay and falling peak caps.
 */
public class SpectrumVisualizer extends Canvas {

    private static final int BAND_COUNT = 36;
    private static final double MIN_DB = -65.0;

    private final double[] smoothedBars = new double[BAND_COUNT];
    private final double[] targetBars = new double[BAND_COUNT];
    private final double[] peakCaps = new double[BAND_COUNT];
    private final double[] peakVelocity = new double[BAND_COUNT];

    private boolean darkTheme = true;
    private boolean playing = false;

    private final AnimationTimer timer;

    public SpectrumVisualizer(double width, double height) {
        super(width, height);
        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                render();
            }
        };
        timer.start();
    }

    public void updateMagnitudes(float[] magnitudes) {
        if (magnitudes == null || magnitudes.length == 0) return;
        int limit = Math.min(BAND_COUNT, magnitudes.length);
        for (int i = 0; i < limit; i++) {
            float db = magnitudes[i];
            double normalized = Math.max(0.0, Math.min(1.0, (db - MIN_DB) / Math.abs(MIN_DB)));
            // Subtle perceptual boost for higher frequencies
            double boosted = Math.min(1.0, Math.pow(normalized, 0.85) * (1.0 + i * 0.012));
            targetBars[i] = boosted;
        }
    }

    public void setPlaying(boolean playing) {
        this.playing = playing;
        if (!playing) {
            for (int i = 0; i < BAND_COUNT; i++) {
                targetBars[i] = 0.0;
            }
        }
    }

    public void setDarkTheme(boolean darkTheme) {
        this.darkTheme = darkTheme;
    }

    public void stop() {
        timer.stop();
    }

    private void render() {
        double w = getWidth();
        double h = getHeight();
        if (w <= 0 || h <= 0) return;

        GraphicsContext gc = getGraphicsContext2D();
        gc.clearRect(0, 0, w, h);

        double gap = Math.max(2.0, w * 0.008);
        double barWidth = Math.max(2.0, (w - gap * (BAND_COUNT - 1)) / BAND_COUNT);

        Color lowColor = darkTheme ? Color.web("#6C5CE7") : Color.web("#5B4FE0");
        Color midColor = darkTheme ? Color.web("#00CEC9") : Color.web("#00A8A3");
        Color topColor = darkTheme ? Color.web("#A29BFE") : Color.web("#74B9FF");
        Color peakColor = darkTheme ? Color.web("#FFFFFF", 0.88) : Color.web("#1E2433", 0.82);
        Color idleColor = darkTheme ? Color.rgb(255, 255, 255, 0.08) : Color.rgb(30, 36, 51, 0.09);

        LinearGradient barGradient = new LinearGradient(0, 1, 0, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, lowColor),
                new Stop(0.55, midColor),
                new Stop(1.0, topColor));

        for (int i = 0; i < BAND_COUNT; i++) {
            double target = playing ? targetBars[i] : 0.0;
            if (target > smoothedBars[i]) {
                smoothedBars[i] += (target - smoothedBars[i]) * 0.45;
            } else {
                smoothedBars[i] += (target - smoothedBars[i]) * 0.16;
            }

            if (smoothedBars[i] > peakCaps[i]) {
                peakCaps[i] = smoothedBars[i];
                peakVelocity[i] = 0.0;
            } else {
                peakVelocity[i] += 0.0014;
                peakCaps[i] = Math.max(0.0, peakCaps[i] - peakVelocity[i]);
            }

            double x = i * (barWidth + gap);
            double barH = Math.max(3.0, smoothedBars[i] * (h - 6.0));
            double y = h - barH;

            // Idle baseline pill
            gc.setFill(idleColor);
            gc.fillRoundRect(x, h - 3.0, barWidth, 3.0, 2, 2);

            // Active frequency bar
            if (barH > 3.5) {
                gc.setFill(barGradient);
                gc.fillRoundRect(x, y, barWidth, barH, 3, 3);
            }

            // Falling peak cap
            if (peakCaps[i] > 0.03) {
                double peakY = Math.max(1.0, h - peakCaps[i] * (h - 6.0) - 3.0);
                gc.setFill(peakColor);
                gc.fillRoundRect(x, peakY, barWidth, 2.2, 1.5, 1.5);
            }
        }
    }
}
