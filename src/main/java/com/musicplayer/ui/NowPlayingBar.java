package com.musicplayer.ui;

import com.musicplayer.model.RepeatMode;
import com.musicplayer.model.Track;
import com.musicplayer.service.AudioPlayerService;
import com.musicplayer.service.LibraryScannerService;
import javafx.animation.RotateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.util.function.Consumer;

/**
 * Bottom playback control bar featuring track info, rotating artwork indicator,
 * transport controls, interactive seek bar with hover tooltip and remaining-time toggle,
 * 60fps spectrum visualizer, speed selector, volume/mute, and queue toggle.
 */
public class NowPlayingBar extends HBox {

    private final AudioPlayerService playerService;
    private final SpectrumVisualizer visualizer = new SpectrumVisualizer(160, 44);

    private final ImageView artworkView = new ImageView();
    private final StackPane artworkWrapper = new StackPane(artworkView);
    private final RotateTransition vinylRotation;
    private final Label titleLabel = new Label("No Track Selected");
    private final Label artistLabel = new Label("Select a song to play");
    private final VBox metaBox = new VBox(2, titleLabel, artistLabel);
    private final Button favBtn = new Button("♡");

    private final Button shuffleBtn = new Button("⇄");
    private final Button prevBtn = new Button("⏮");
    private final Button playPauseBtn = new Button("▶");
    private final Button nextBtn = new Button("⏭");
    private final Button repeatBtn = new Button("↻");

    private final Label elapsedLabel = new Label("00:00");
    private final Slider seekSlider = new Slider(0, 1, 0);
    private final Label durationLabel = new Label("00:00");
    private final Tooltip seekTooltip = new Tooltip("00:00");

    private final ComboBox<String> speedCombo = new ComboBox<>();
    private final Button muteBtn = new Button("🔊");
    private final Slider volumeSlider = new Slider(0, 1, 0.75);
    private final Button queueBtn = new Button("☰");

    private boolean showRemainingTime = false;
    private boolean userDraggingSeek = false;

    public NowPlayingBar(
            AudioPlayerService playerService,
            Consumer<Track> onToggleFavorite,
            Runnable onToggleQueue,
            Runnable onOpenNowPlaying
    ) {
        this.playerService = playerService;

        setAlignment(Pos.CENTER);
        setSpacing(18);
        setPadding(new Insets(12, 22, 12, 22));
        setMinHeight(92);
        setPrefHeight(96);
        getStyleClass().add("now-playing-bar");

        // --- Left: Track Info + Artwork ---
        artworkView.setFitWidth(56);
        artworkView.setFitHeight(56);
        artworkView.setPreserveRatio(true);
        Circle artClip = new Circle(28, 28, 28);
        artworkView.setClip(artClip);
        artworkWrapper.getStyleClass().add("bar-artwork-ring");
        artworkWrapper.setOnMouseClicked(e -> {
            if (onOpenNowPlaying != null) onOpenNowPlaying.run();
        });
        vinylRotation = TransitionHelper.createVinylRotation(artworkView);

        titleLabel.getStyleClass().add("bar-track-title");
        artistLabel.getStyleClass().add("bar-track-artist");
        metaBox.setAlignment(Pos.CENTER_LEFT);
        metaBox.setMinWidth(130);
        metaBox.setPrefWidth(175);
        metaBox.setMaxWidth(210);

        favBtn.getStyleClass().add("icon-button");
        TransitionHelper.attachButtonFeedback(favBtn);
        favBtn.setOnAction(e -> {
            Track t = playerService.getCurrentTrack();
            if (t != null && onToggleFavorite != null) {
                onToggleFavorite.accept(t);
                updateFavoriteButton(t);
            }
        });

        HBox leftBox = new HBox(12, artworkWrapper, metaBox, favBtn);
        leftBox.setAlignment(Pos.CENTER_LEFT);
        leftBox.setMinWidth(260);

        // --- Center: Transport + Seek Bar ---
        shuffleBtn.getStyleClass().add("transport-secondary-btn");
        shuffleBtn.setTooltip(new Tooltip("Shuffle (S)"));
        shuffleBtn.setOnAction(e -> playerService.toggleShuffle());

        prevBtn.getStyleClass().add("transport-btn");
        prevBtn.setTooltip(new Tooltip("Previous (P)"));
        prevBtn.setOnAction(e -> playerService.previous());

        playPauseBtn.getStyleClass().add("play-pause-btn");
        playPauseBtn.setTooltip(new Tooltip("Play / Pause (Space)"));
        playPauseBtn.setOnAction(e -> playerService.togglePlayPause());

        nextBtn.getStyleClass().add("transport-btn");
        nextBtn.setTooltip(new Tooltip("Next (N)"));
        nextBtn.setOnAction(e -> playerService.next());

        repeatBtn.getStyleClass().add("transport-secondary-btn");
        repeatBtn.setTooltip(new Tooltip("Repeat (R)"));
        repeatBtn.setOnAction(e -> playerService.cycleRepeatMode());

        for (Button b : new Button[]{shuffleBtn, prevBtn, playPauseBtn, nextBtn, repeatBtn}) {
            TransitionHelper.attachButtonFeedback(b);
        }

        HBox transportRow = new HBox(14, shuffleBtn, prevBtn, playPauseBtn, nextBtn, repeatBtn);
        transportRow.setAlignment(Pos.CENTER);

        elapsedLabel.getStyleClass().add("time-label");
        durationLabel.getStyleClass().add("time-label-clickable");
        durationLabel.setTooltip(new Tooltip("Click to toggle remaining / total time"));
        durationLabel.setOnMouseClicked(e -> {
            showRemainingTime = !showRemainingTime;
            updateTimeLabels();
        });

        seekSlider.getStyleClass().add("seek-slider");
        HBox.setHgrow(seekSlider, Priority.ALWAYS);
        configureSeekSlider();

        HBox seekRow = new HBox(10, elapsedLabel, seekSlider, durationLabel);
        seekRow.setAlignment(Pos.CENTER);
        seekRow.setMaxWidth(540);

        VBox centerBox = new VBox(6, transportRow, seekRow);
        centerBox.setAlignment(Pos.CENTER);
        HBox.setHgrow(centerBox, Priority.ALWAYS);

        // --- Right: Visualizer + Speed + Volume + Queue ---
        StackPane vizBox = new StackPane(visualizer);
        vizBox.setMinWidth(140);
        vizBox.setPrefWidth(160);
        vizBox.setMaxHeight(46);
        vizBox.getStyleClass().add("mini-visualizer-box");

        speedCombo.getItems().addAll("0.75x", "1.0x", "1.25x", "1.5x");
        speedCombo.setValue("1.0x");
        speedCombo.getStyleClass().add("speed-combo");
        speedCombo.setTooltip(new Tooltip("Playback Speed"));
        speedCombo.setOnAction(e -> {
            String val = speedCombo.getValue();
            if (val != null) {
                double rate = Double.parseDouble(val.replace("x", ""));
                playerService.playbackRateProperty().set(rate);
            }
        });

        muteBtn.getStyleClass().add("icon-button");
        muteBtn.setTooltip(new Tooltip("Mute / Unmute (M)"));
        muteBtn.setOnAction(e -> playerService.toggleMute());
        TransitionHelper.attachButtonFeedback(muteBtn);

        volumeSlider.getStyleClass().add("volume-slider");
        volumeSlider.setPrefWidth(92);
        volumeSlider.valueProperty().bindBidirectional(playerService.volumeProperty());

        queueBtn.getStyleClass().add("icon-button");
        queueBtn.setTooltip(new Tooltip("Toggle Play Queue"));
        queueBtn.setOnAction(e -> {
            if (onToggleQueue != null) onToggleQueue.run();
        });
        TransitionHelper.attachButtonFeedback(queueBtn);

        HBox rightBox = new HBox(10, vizBox, speedCombo, muteBtn, volumeSlider, queueBtn);
        rightBox.setAlignment(Pos.CENTER_RIGHT);

        getChildren().addAll(leftBox, centerBox, rightBox);

        bindServiceListeners();
    }

    private void configureSeekSlider() {
        seekSlider.setOnMousePressed(e -> {
            userDraggingSeek = true;
            playerService.setSeeking(true);
            jumpSliderToMouse(e.getX());
        });
        seekSlider.setOnMouseDragged(e -> {
            userDraggingSeek = true;
            updateTimeLabelsFromSlider(seekSlider.getValue());
        });
        seekSlider.setOnMouseReleased(e -> {
            double targetMs = seekSlider.getValue();
            userDraggingSeek = false;
            playerService.setSeeking(false);
            playerService.seek(Duration.millis(targetMs));
        });

        seekSlider.setOnMouseMoved(e -> {
            double total = playerService.totalDurationMillisProperty().get();
            if (total <= 0 || seekSlider.getWidth() <= 0) return;
            double ratio = Math.max(0.0, Math.min(1.0, e.getX() / seekSlider.getWidth()));
            seekTooltip.setText(Track.formatMillis(ratio * total));
            Tooltip.install(seekSlider, seekTooltip);
        });
    }

    private void jumpSliderToMouse(double mouseX) {
        double total = playerService.totalDurationMillisProperty().get();
        if (total <= 0 || seekSlider.getWidth() <= 0) return;
        double ratio = Math.max(0.0, Math.min(1.0, mouseX / seekSlider.getWidth()));
        seekSlider.setValue(ratio * total);
        updateTimeLabelsFromSlider(seekSlider.getValue());
    }

    private void bindServiceListeners() {
        playerService.currentTrackProperty().addListener((obs, oldT, newT) -> {
            if (newT == null) {
                titleLabel.setText("No Track Selected");
                artistLabel.setText("Select a song to play");
                artworkView.setImage(null);
                favBtn.setText("♡");
                favBtn.getStyleClass().remove("heart-active");
            } else {
                titleLabel.setText(newT.getTitle());
                artistLabel.setText(newT.getArtist());
                if (newT.getArtwork() == null) {
                    newT.setArtwork(LibraryScannerService.generateFallbackArtwork(newT, 160));
                }
                artworkView.setImage(newT.getArtwork());
                updateFavoriteButton(newT);
                TransitionHelper.animateTrackSwitch(artworkWrapper, metaBox);
            }
        });

        playerService.playingProperty().addListener((obs, o, playing) -> {
            playPauseBtn.setText(playing ? "⏸" : "▶");
            visualizer.setPlaying(playing);
            if (playing) {
                vinylRotation.play();
            } else {
                vinylRotation.pause();
            }
        });

        playerService.totalDurationMillisProperty().addListener((obs, o, total) -> {
            double max = Math.max(1.0, total.doubleValue());
            seekSlider.setMax(max);
            updateTimeLabels();
        });

        playerService.currentTimeMillisProperty().addListener((obs, o, cur) -> {
            if (!userDraggingSeek) {
                seekSlider.setValue(cur.doubleValue());
                updateTimeLabels();
            }
        });

        playerService.mutedProperty().addListener((obs, o, muted) -> updateMuteIcon());
        playerService.volumeProperty().addListener((obs, o, v) -> updateMuteIcon());

        playerService.shuffleEnabledProperty().addListener((obs, o, shuf) -> {
            shuffleBtn.getStyleClass().remove("mode-active");
            if (shuf) shuffleBtn.getStyleClass().add("mode-active");
        });

        playerService.repeatModeProperty().addListener((obs, o, mode) -> {
            repeatBtn.getStyleClass().remove("mode-active");
            if (mode == RepeatMode.REPEAT_ONE) {
                repeatBtn.setText("↻¹");
                repeatBtn.getStyleClass().add("mode-active");
            } else if (mode == RepeatMode.REPEAT_ALL) {
                repeatBtn.setText("↻");
                repeatBtn.getStyleClass().add("mode-active");
            } else {
                repeatBtn.setText("↻");
            }
        });
    }

    private void updateMuteIcon() {
        if (playerService.mutedProperty().get() || playerService.volumeProperty().get() <= 0.01) {
            muteBtn.setText("🔇");
        } else if (playerService.volumeProperty().get() < 0.45) {
            muteBtn.setText("🔉");
        } else {
            muteBtn.setText("🔊");
        }
    }

    private void updateTimeLabels() {
        updateTimeLabelsFromSlider(playerService.currentTimeMillisProperty().get());
    }

    private void updateTimeLabelsFromSlider(double currentMs) {
        double totalMs = playerService.totalDurationMillisProperty().get();
        elapsedLabel.setText(Track.formatMillis(currentMs));
        if (showRemainingTime && totalMs > 0) {
            double remaining = Math.max(0, totalMs - currentMs);
            durationLabel.setText("-" + Track.formatMillis(remaining));
        } else {
            durationLabel.setText(Track.formatMillis(totalMs));
        }
    }

    public void updateFavoriteButton(Track track) {
        if (track == null) return;
        favBtn.setText(track.isFavorite() ? "♥" : "♡");
        favBtn.getStyleClass().remove("heart-active");
        if (track.isFavorite()) {
            favBtn.getStyleClass().add("heart-active");
        }
    }

    public void setDarkTheme(boolean darkTheme) {
        visualizer.setDarkTheme(darkTheme);
    }

    public void setSpeedSelection(double rate) {
        String label = rate + "x";
        if (speedCombo.getItems().contains(label)) {
            speedCombo.setValue(label);
        }
    }

    public SpectrumVisualizer getVisualizer() {
        return visualizer;
    }
}
