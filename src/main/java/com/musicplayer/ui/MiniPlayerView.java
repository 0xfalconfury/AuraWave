package com.musicplayer.ui;

import com.musicplayer.model.Track;
import com.musicplayer.service.AudioPlayerService;
import com.musicplayer.service.LibraryScannerService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/**
 * Compact floating Mini-Player mode with artwork, title/artist, transport controls,
 * mini seek bar, and expand button to return to the full studio layout.
 */
public class MiniPlayerView extends VBox {

    private final AudioPlayerService playerService;
    private final ImageView artworkView = new ImageView();
    private final Label titleLabel = new Label("No Track Selected");
    private final Label artistLabel = new Label("AuraWave");
    private final Button prevBtn = new Button("⏮");
    private final Button playPauseBtn = new Button("▶");
    private final Button nextBtn = new Button("⏭");
    private final Slider miniSeek = new Slider(0, 1, 0);
    private boolean dragging = false;

    public MiniPlayerView(AudioPlayerService playerService, Runnable onExpandFullMode) {
        this.playerService = playerService;

        setSpacing(8);
        setPadding(new Insets(12, 16, 10, 16));
        getStyleClass().add("mini-player-root");

        artworkView.setFitWidth(48);
        artworkView.setFitHeight(48);
        artworkView.setPreserveRatio(true);
        Rectangle clip = new Rectangle(48, 48);
        clip.setArcWidth(10);
        clip.setArcHeight(10);
        artworkView.setClip(clip);

        titleLabel.getStyleClass().add("bar-track-title");
        artistLabel.getStyleClass().add("bar-track-artist");
        VBox meta = new VBox(2, titleLabel, artistLabel);
        meta.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(meta, Priority.ALWAYS);

        prevBtn.getStyleClass().add("transport-btn");
        playPauseBtn.getStyleClass().add("play-pause-btn");
        nextBtn.getStyleClass().add("transport-btn");

        prevBtn.setOnAction(e -> playerService.previous());
        playPauseBtn.setOnAction(e -> playerService.togglePlayPause());
        nextBtn.setOnAction(e -> playerService.next());

        Button expandBtn = new Button("⤢");
        expandBtn.getStyleClass().add("icon-button");
        expandBtn.setTooltip(new Tooltip("Return to Full Player"));
        expandBtn.setOnAction(e -> {
            if (onExpandFullMode != null) onExpandFullMode.run();
        });

        for (Button b : new Button[]{prevBtn, playPauseBtn, nextBtn, expandBtn}) {
            TransitionHelper.attachButtonFeedback(b);
        }

        HBox topRow = new HBox(12, artworkView, meta, prevBtn, playPauseBtn, nextBtn, expandBtn);
        topRow.setAlignment(Pos.CENTER_LEFT);

        miniSeek.getStyleClass().add("seek-slider");
        miniSeek.setOnMousePressed(e -> {
            dragging = true;
            playerService.setSeeking(true);
        });
        miniSeek.setOnMouseReleased(e -> {
            dragging = false;
            playerService.setSeeking(false);
            playerService.seek(Duration.millis(miniSeek.getValue()));
        });

        getChildren().addAll(topRow, miniSeek);
        bind();
    }

    private void bind() {
        playerService.currentTrackProperty().addListener((obs, o, t) -> updateTrack(t));
        playerService.playingProperty().addListener((obs, o, playing) -> playPauseBtn.setText(playing ? "⏸" : "▶"));
        playerService.totalDurationMillisProperty().addListener((obs, o, total) -> miniSeek.setMax(Math.max(1.0, total.doubleValue())));
        playerService.currentTimeMillisProperty().addListener((obs, o, cur) -> {
            if (!dragging) miniSeek.setValue(cur.doubleValue());
        });
        updateTrack(playerService.getCurrentTrack());
        playPauseBtn.setText(playerService.isPlaying() ? "⏸" : "▶");
    }

    private void updateTrack(Track t) {
        if (t == null) {
            titleLabel.setText("No Track Selected");
            artistLabel.setText("AuraWave");
            artworkView.setImage(null);
        } else {
            titleLabel.setText(t.getTitle());
            artistLabel.setText(t.getArtist());
            if (t.getArtwork() == null) {
                t.setArtwork(LibraryScannerService.generateFallbackArtwork(t, 120));
            }
            artworkView.setImage(t.getArtwork());
        }
    }
}
