package com.musicplayer.service;

import com.musicplayer.model.Track;
import javafx.application.Platform;
import javafx.collections.MapChangeListener;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Scans audio files/directories, extracts embedded metadata via JavaFX Media,
 * parses filename fallbacks, and generates gradient vinyl/waveform fallback artwork.
 */
public class LibraryScannerService {

    public static final Set<String> SUPPORTED_EXTENSIONS = Set.of(".mp3", ".wav", ".m4a", ".aac");

    private static final String[] PALETTE = {
            "#6C5CE7", "#00B894", "#E17055", "#0984E3", "#E84393", "#FDCB6E", "#00CEC9", "#A29BFE"
    };

    public List<Track> importFiles(List<File> files, Consumer<Track> onMetadataUpdated) {
        List<Track> imported = new ArrayList<>();
        if (files == null) return imported;
        for (File file : files) {
            if (file != null && file.isFile() && isSupportedAudio(file.getName())) {
                Track track = createTrackFromFile(file);
                imported.add(track);
                extractMetadataAsync(track, onMetadataUpdated);
            }
        }
        return imported;
    }

    public List<Track> scanDirectory(File directory, Consumer<Track> onMetadataUpdated) {
        List<Track> imported = new ArrayList<>();
        if (directory == null || !directory.isDirectory()) return imported;
        try (Stream<Path> walk = Files.walk(directory.toPath())) {
            walk.filter(Files::isRegularFile)
                    .filter(p -> isSupportedAudio(p.getFileName().toString()))
                    .forEach(p -> {
                        Track track = createTrackFromFile(p.toFile());
                        imported.add(track);
                        extractMetadataAsync(track, onMetadataUpdated);
                    });
        } catch (IOException e) {
            System.err.println("Error scanning directory " + directory + ": " + e.getMessage());
        }
        return imported;
    }

    public boolean isSupportedAudio(String filename) {
        String lower = filename.toLowerCase(Locale.ROOT);
        for (String ext : SUPPORTED_EXTENSIONS) {
            if (lower.endsWith(ext)) return true;
        }
        return false;
    }

    private Track createTrackFromFile(File file) {
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        String baseName = dot > 0 ? name.substring(0, dot) : name;

        String artist = "Unknown Artist";
        String title = baseName.trim();
        int sep = baseName.indexOf(" - ");
        if (sep > 0 && sep + 3 < baseName.length()) {
            artist = baseName.substring(0, sep).trim();
            title = baseName.substring(sep + 3).trim();
        }

        String seedColor = PALETTE[Math.abs(baseName.hashCode()) % PALETTE.length];
        Track track = new Track(
                UUID.randomUUID().toString(),
                title,
                artist,
                "Local Library",
                0,
                file.toURI().toString(),
                null,
                false,
                seedColor
        );
        track.setArtwork(generateFallbackArtwork(track, 160));
        return track;
    }

    /**
     * Loads embedded ID3/MP4 metadata using a temporary MediaPlayer and disposes it once READY.
     */
    public void extractMetadataAsync(Track track, Consumer<Track> onMetadataUpdated) {
        if (track == null || track.getSourceUri() == null) return;
        Platform.runLater(() -> {
            try {
                Media media = new Media(track.getSourceUri());
                MediaPlayer probe = new MediaPlayer(media);

                media.getMetadata().addListener((MapChangeListener<String, Object>) change -> {
                    if (change.wasAdded()) {
                        applyMetadataKey(track, change.getKey(), change.getValueAdded());
                    }
                });

                probe.setOnReady(() -> {
                    media.getMetadata().forEach((k, v) -> applyMetadataKey(track, k, v));
                    if (media.getDuration() != null && !media.getDuration().isUnknown()) {
                        track.setDurationMillis(media.getDuration().toMillis());
                    }
                    if (track.getArtwork() == null) {
                        track.setArtwork(generateFallbackArtwork(track, 160));
                    }
                    probe.dispose();
                    if (onMetadataUpdated != null) {
                        onMetadataUpdated.accept(track);
                    }
                });

                probe.setOnError(probe::dispose);
            } catch (Exception ignored) {
                // Fallback metadata remains intact
            }
        });
    }

    private void applyMetadataKey(Track track, String key, Object value) {
        if (value == null) return;
        switch (key.toLowerCase(Locale.ROOT)) {
            case "title" -> {
                String s = value.toString().trim();
                if (!s.isEmpty()) track.setTitle(s);
            }
            case "artist", "album artist" -> {
                String s = value.toString().trim();
                if (!s.isEmpty()) track.setArtist(s);
            }
            case "album" -> {
                String s = value.toString().trim();
                if (!s.isEmpty()) track.setAlbum(s);
            }
            case "image" -> {
                if (value instanceof Image img && !img.isError()) {
                    track.setArtwork(img);
                }
            }
        }
    }

    /**
     * Generates a sleek gradient vinyl & waveform cover image when embedded artwork is unavailable.
     */
    public static Image generateFallbackArtwork(Track track, int size) {
        Canvas canvas = new Canvas(size, size);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        Color base = Color.web(track != null && track.getArtworkSeedColor() != null
                ? track.getArtworkSeedColor()
                : "#6C5CE7");
        Color darker = base.darker().darker();
        Color brighter = base.brighter();

        // Background gradient
        gc.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, darker),
                new Stop(0.55, base),
                new Stop(1, brighter)));
        gc.fillRect(0, 0, size, size);

        // Subtle radial glow
        gc.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 255, 255, 0.16)),
                new Stop(1, Color.TRANSPARENT)));
        gc.fillOval(size * 0.1, size * 0.1, size * 0.8, size * 0.8);

        // Vinyl disc rings
        double cx = size / 2.0;
        double cy = size / 2.0;
        double rOuter = size * 0.36;
        gc.setFill(Color.rgb(18, 20, 28, 0.85));
        gc.fillOval(cx - rOuter, cy - rOuter, rOuter * 2, rOuter * 2);

        gc.setStroke(Color.rgb(255, 255, 255, 0.14));
        gc.setLineWidth(1.2);
        for (double frac : new double[]{0.30, 0.24, 0.18}) {
            double r = size * frac;
            gc.strokeOval(cx - r, cy - r, r * 2, r * 2);
        }

        // Center label & spindle hole
        double rLabel = size * 0.12;
        gc.setFill(base.brighter());
        gc.fillOval(cx - rLabel, cy - rLabel, rLabel * 2, rLabel * 2);

        double rHole = size * 0.035;
        gc.setFill(Color.rgb(15, 17, 23));
        gc.fillOval(cx - rHole, cy - rHole, rHole * 2, rHole * 2);

        // Decorative waveform bars at bottom
        int bars = 14;
        double barW = (size * 0.65) / bars;
        double startX = size * 0.175;
        int seed = track != null ? Math.abs(track.getTitle().hashCode()) : 42;
        gc.setFill(Color.rgb(255, 255, 255, 0.35));
        for (int i = 0; i < bars; i++) {
            double h = size * (0.04 + 0.08 * Math.abs(Math.sin((seed + i * 3) * 0.7)));
            gc.fillRoundRect(startX + i * barW + 1, size - h - size * 0.06, Math.max(2, barW - 2), h, 2, 2);
        }

        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        return canvas.snapshot(params, null);
    }
}
