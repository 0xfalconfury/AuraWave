package com.musicplayer.service;

import com.musicplayer.model.RepeatMode;
import com.musicplayer.model.Track;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.media.AudioEqualizer;
import javafx.scene.media.EqualizerBand;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

/**
 * Core playback engine wrapping JavaFX MediaPlayer with queue management,
 * Fisher-Yates shuffle, repeat modes, logarithmic volume, 250ms audio fades,
 * 10-band AudioEqualizer, and 60fps AudioSpectrumListener support.
 */
public class AudioPlayerService {

    public static final double[] EQ_FREQUENCIES = {
            32, 64, 125, 250, 500, 1000, 2000, 4000, 8000, 16000
    };

    public static final String[] EQ_LABELS = {
            "32Hz", "64Hz", "125Hz", "250Hz", "500Hz", "1kHz", "2kHz", "4kHz", "8kHz", "16kHz"
    };

    public static final Map<String, double[]> EQ_PRESETS = createPresets();

    private static Map<String, double[]> createPresets() {
        Map<String, double[]> presets = new LinkedHashMap<>();
        presets.put("Flat", new double[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0});
        presets.put("Bass Boost", new double[]{6, 5, 4, 2, 0, 0, 0, 1, 2, 2});
        presets.put("Vocal", new double[]{-2, -1, 0, 2, 4, 4, 3, 1, 0, -1});
        presets.put("Rock", new double[]{4, 3, 1, -1, -2, 0, 2, 4, 5, 4});
        presets.put("Electronic", new double[]{5, 4, 2, 0, -2, 1, 2, 4, 5, 6});
        presets.put("Acoustic", new double[]{3, 2, 1, 1, 2, 1, 2, 3, 2, 1});
        presets.put("Jazz", new double[]{3, 2, 1, 2, -1, -1, 0, 2, 3, 3});
        return Collections.unmodifiableMap(presets);
    }

    private static final double FADE_DURATION_MS = 250.0;
    private static final int SPECTRUM_BANDS = 48;

    private final ObjectProperty<Track> currentTrack = new SimpleObjectProperty<>();
    private final BooleanProperty playing = new SimpleBooleanProperty(false);
    private final DoubleProperty currentTimeMillis = new SimpleDoubleProperty(0);
    private final DoubleProperty totalDurationMillis = new SimpleDoubleProperty(0);
    private final DoubleProperty volume = new SimpleDoubleProperty(0.75);
    private final BooleanProperty muted = new SimpleBooleanProperty(false);
    private final DoubleProperty playbackRate = new SimpleDoubleProperty(1.0);
    private final BooleanProperty shuffleEnabled = new SimpleBooleanProperty(false);
    private final ObjectProperty<RepeatMode> repeatMode = new SimpleObjectProperty<>(RepeatMode.OFF);
    private final BooleanProperty eqEnabled = new SimpleBooleanProperty(true);

    private final ObservableList<Track> queue = FXCollections.observableArrayList();
    private final List<Track> originalQueue = new ArrayList<>();
    private final double[] eqGains = new double[10];

    private int currentIndex = -1;
    private double preMuteVolume = 0.75;
    private MediaPlayer mediaPlayer;
    private Timeline fadeTimeline;
    private boolean isSeeking = false;
    private Duration pendingSeek = null;

    private Consumer<float[]> spectrumConsumer;
    private Consumer<String> errorHandler;
    private Runnable onStateChanged;

    public AudioPlayerService() {
        volume.addListener((obs, oldV, newV) -> {
            if (!muted.get() && newV.doubleValue() > 0) {
                preMuteVolume = newV.doubleValue();
            }
            applyEffectiveVolume();
        });
        muted.addListener((obs, oldM, newM) -> applyEffectiveVolume());
        playbackRate.addListener((obs, oldR, newR) -> {
            if (mediaPlayer != null && mediaPlayer.getStatus() == MediaPlayer.Status.READY
                    || (mediaPlayer != null && mediaPlayer.getStatus() == MediaPlayer.Status.PLAYING)
                    || (mediaPlayer != null && mediaPlayer.getStatus() == MediaPlayer.Status.PAUSED)) {
                mediaPlayer.setRate(newR.doubleValue());
            }
        });
    }

    public void setSpectrumConsumer(Consumer<float[]> spectrumConsumer) {
        this.spectrumConsumer = spectrumConsumer;
    }

    public void setErrorHandler(Consumer<String> errorHandler) {
        this.errorHandler = errorHandler;
    }

    public void setOnStateChanged(Runnable onStateChanged) {
        this.onStateChanged = onStateChanged;
    }

    public void setSeeking(boolean seeking) {
        this.isSeeking = seeking;
    }

    // --- Queue & Playback Control ---

    public void playQueue(List<Track> tracks, int startIndex) {
        if (tracks == null || tracks.isEmpty()) return;
        originalQueue.clear();
        originalQueue.addAll(tracks);

        Track target = tracks.get(Math.max(0, Math.min(startIndex, tracks.size() - 1)));
        if (shuffleEnabled.get()) {
            rebuildShuffledQueue(target);
            currentIndex = 0;
        } else {
            queue.setAll(originalQueue);
            currentIndex = queue.indexOf(target);
        }
        loadAndPlay(target, true);
    }

    public void loadTrackWithoutPlaying(Track track) {
        if (track == null) return;
        if (queue.isEmpty()) {
            originalQueue.add(track);
            queue.add(track);
            currentIndex = 0;
        } else {
            int idx = queue.indexOf(track);
            if (idx >= 0) {
                currentIndex = idx;
            }
        }
        loadAndPlay(track, false);
    }

    public void playTrackFromQueue(int index) {
        if (index < 0 || index >= queue.size()) return;
        currentIndex = index;
        loadAndPlay(queue.get(index), true);
    }

    public void enqueueNext(Track track) {
        if (track == null) return;
        if (queue.isEmpty()) {
            playQueue(List.of(track), 0);
            return;
        }
        int insertAt = Math.min(queue.size(), currentIndex + 1);
        queue.add(insertAt, track);
        if (!originalQueue.contains(track)) {
            originalQueue.add(track);
        }
        notifyStateChanged();
    }

    public void addToQueue(Track track) {
        if (track == null) return;
        queue.add(track);
        if (!originalQueue.contains(track)) {
            originalQueue.add(track);
        }
        if (currentIndex < 0 && !queue.isEmpty()) {
            currentIndex = 0;
            loadAndPlay(queue.get(0), false);
        }
        notifyStateChanged();
    }

    public void removeFromQueue(int index) {
        if (index < 0 || index >= queue.size()) return;
        Track removed = queue.remove(index);
        originalQueue.remove(removed);

        if (index < currentIndex) {
            currentIndex--;
        } else if (index == currentIndex) {
            if (queue.isEmpty()) {
                stopAndDisposePlayer();
                currentIndex = -1;
                currentTrack.set(null);
                playing.set(false);
                currentTimeMillis.set(0);
                totalDurationMillis.set(0);
            } else {
                currentIndex = Math.min(currentIndex, queue.size() - 1);
                loadAndPlay(queue.get(currentIndex), playing.get());
            }
        }
        notifyStateChanged();
    }

    public void moveQueueItem(int fromIndex, int toIndex) {
        if (fromIndex < 0 || fromIndex >= queue.size() || toIndex < 0 || toIndex >= queue.size() || fromIndex == toIndex) {
            return;
        }
        Track current = getCurrentTrack();
        Track moved = queue.remove(fromIndex);
        queue.add(toIndex, moved);
        if (current != null) {
            currentIndex = queue.indexOf(current);
        }
    }

    public void clearQueue() {
        stopAndDisposePlayer();
        queue.clear();
        originalQueue.clear();
        currentIndex = -1;
        currentTrack.set(null);
        playing.set(false);
        currentTimeMillis.set(0);
        totalDurationMillis.set(0);
        notifyStateChanged();
    }

    public void togglePlayPause() {
        if (mediaPlayer == null) {
            if (!queue.isEmpty()) {
                currentIndex = Math.max(0, currentIndex);
                loadAndPlay(queue.get(currentIndex), true);
            }
            return;
        }
        if (playing.get()) {
            pause();
        } else {
            play();
        }
    }

    public void play() {
        if (mediaPlayer == null) {
            if (!queue.isEmpty()) {
                currentIndex = Math.max(0, currentIndex);
                loadAndPlay(queue.get(currentIndex), true);
            }
            return;
        }
        cancelFade();
        mediaPlayer.setVolume(0);
        mediaPlayer.setRate(playbackRate.get());
        mediaPlayer.play();
        playing.set(true);
        fadeVolume(0, computeTargetVolume(), null);
    }

    public void pause() {
        if (mediaPlayer == null || !playing.get()) return;
        cancelFade();
        playing.set(false);
        double startVol = mediaPlayer.getVolume();
        fadeVolume(startVol, 0.0, () -> {
            if (mediaPlayer != null && !playing.get()) {
                mediaPlayer.pause();
            }
        });
    }

    public void stop() {
        if (mediaPlayer == null) return;
        cancelFade();
        playing.set(false);
        double startVol = mediaPlayer.getVolume();
        fadeVolume(startVol, 0.0, () -> {
            if (mediaPlayer != null) {
                mediaPlayer.stop();
                currentTimeMillis.set(0);
            }
        });
    }

    public void next() {
        if (queue.isEmpty()) return;
        if (currentIndex + 1 < queue.size()) {
            currentIndex++;
            loadAndPlay(queue.get(currentIndex), true);
        } else if (repeatMode.get() == RepeatMode.REPEAT_ALL) {
            currentIndex = 0;
            loadAndPlay(queue.get(currentIndex), true);
        } else {
            stop();
        }
    }

    public void previous() {
        if (queue.isEmpty()) return;
        if (currentTimeMillis.get() > 3000.0 && mediaPlayer != null) {
            seek(Duration.ZERO);
            if (!playing.get()) {
                play();
            }
            return;
        }
        if (currentIndex - 1 >= 0) {
            currentIndex--;
            loadAndPlay(queue.get(currentIndex), true);
        } else if (repeatMode.get() == RepeatMode.REPEAT_ALL) {
            currentIndex = queue.size() - 1;
            loadAndPlay(queue.get(currentIndex), true);
        } else {
            seek(Duration.ZERO);
        }
    }

    public void seek(Duration target) {
        if (target == null) return;
        if (mediaPlayer == null) return;
        MediaPlayer.Status status = mediaPlayer.getStatus();
        if (status == MediaPlayer.Status.READY
                || status == MediaPlayer.Status.PLAYING
                || status == MediaPlayer.Status.PAUSED
                || status == MediaPlayer.Status.STOPPED) {
            mediaPlayer.seek(target);
            currentTimeMillis.set(target.toMillis());
        } else {
            pendingSeek = target;
        }
    }

    public void seekRelative(double deltaMillis) {
        double total = totalDurationMillis.get();
        if (total <= 0) return;
        double target = Math.max(0, Math.min(total, currentTimeMillis.get() + deltaMillis));
        seek(Duration.millis(target));
    }

    public void toggleShuffle() {
        setShuffleEnabled(!shuffleEnabled.get());
    }

    public void setShuffleEnabled(boolean enabled) {
        if (shuffleEnabled.get() == enabled) return;
        shuffleEnabled.set(enabled);
        Track current = getCurrentTrack();

        if (enabled) {
            rebuildShuffledQueue(current);
            currentIndex = current != null ? queue.indexOf(current) : (queue.isEmpty() ? -1 : 0);
        } else {
            if (!originalQueue.isEmpty()) {
                queue.setAll(originalQueue);
                currentIndex = current != null ? queue.indexOf(current) : (queue.isEmpty() ? -1 : 0);
            }
        }
        notifyStateChanged();
    }

    private void rebuildShuffledQueue(Track anchor) {
        List<Track> pool = new ArrayList<>(originalQueue.isEmpty() ? queue : originalQueue);
        if (pool.isEmpty()) return;
        if (anchor != null) {
            pool.remove(anchor);
        }
        // Fisher-Yates shuffle
        Random rnd = new Random();
        for (int i = pool.size() - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            Track tmp = pool.get(i);
            pool.set(i, pool.get(j));
            pool.set(j, tmp);
        }
        if (anchor != null) {
            pool.add(0, anchor);
        }
        queue.setAll(pool);
    }

    public void cycleRepeatMode() {
        repeatMode.set(repeatMode.get().next());
        notifyStateChanged();
    }

    public void setRepeatMode(RepeatMode mode) {
        if (mode != null) {
            repeatMode.set(mode);
            notifyStateChanged();
        }
    }

    public void toggleMute() {
        if (muted.get()) {
            muted.set(false);
            if (volume.get() <= 0.001) {
                volume.set(preMuteVolume > 0.05 ? preMuteVolume : 0.75);
            }
        } else {
            if (volume.get() > 0.001) {
                preMuteVolume = volume.get();
            }
            muted.set(true);
        }
        notifyStateChanged();
    }

    // --- Equalizer ---

    public void setEqEnabled(boolean enabled) {
        eqEnabled.set(enabled);
        applyEqualizerToPlayer();
        notifyStateChanged();
    }

    public void setEqBandGain(int bandIndex, double gainDb) {
        if (bandIndex < 0 || bandIndex >= 10) return;
        eqGains[bandIndex] = Math.max(-12.0, Math.min(12.0, gainDb));
        applyEqualizerToPlayer();
        notifyStateChanged();
    }

    public void setEqBandGains(double[] gains) {
        if (gains == null || gains.length != 10) return;
        for (int i = 0; i < 10; i++) {
            eqGains[i] = Math.max(-12.0, Math.min(12.0, gains[i]));
        }
        applyEqualizerToPlayer();
        notifyStateChanged();
    }

    public double[] getEqGains() {
        return eqGains.clone();
    }

    private void applyEqualizerToPlayer() {
        if (mediaPlayer == null) return;
        AudioEqualizer eq = mediaPlayer.getAudioEqualizer();
        if (eq == null) return;
        eq.setEnabled(eqEnabled.get());

        ObservableList<EqualizerBand> bands = eq.getBands();
        if (bands.size() != 10) {
            bands.clear();
            for (int i = 0; i < 10; i++) {
                double bw = i == 0 ? 32 : EQ_FREQUENCIES[i] * 0.65;
                bands.add(new EqualizerBand(EQ_FREQUENCIES[i], bw, eqGains[i]));
            }
        } else {
            for (int i = 0; i < 10; i++) {
                bands.get(i).setCenterFrequency(EQ_FREQUENCIES[i]);
                bands.get(i).setGain(eqGains[i]);
            }
        }
    }

    // --- Internal MediaPlayer Lifecycle ---

    private void loadAndPlay(Track track, boolean autoPlay) {
        stopAndDisposePlayer();
        currentTrack.set(track);
        currentTimeMillis.set(0);
        pendingSeek = null;

        if (track.getDurationMillis() > 0) {
            totalDurationMillis.set(track.getDurationMillis());
        } else {
            totalDurationMillis.set(0);
        }

        String resolvedUri = resolveTrackUri(track);
        if (resolvedUri == null) {
            reportError("Audio source not found for: " + track.getTitle());
            playing.set(false);
            return;
        }

        try {
            Media media = new Media(resolvedUri);
            MediaPlayer player = new MediaPlayer(media);
            this.mediaPlayer = player;

            player.setAudioSpectrumNumBands(SPECTRUM_BANDS);
            player.setAudioSpectrumInterval(1.0 / 60.0);
            player.setAudioSpectrumThreshold(-65);
            player.setAudioSpectrumListener((timestamp, duration, magnitudes, phases) -> {
                if (spectrumConsumer != null) {
                    spectrumConsumer.accept(magnitudes);
                }
            });

            player.currentTimeProperty().addListener((obs, oldT, newT) -> {
                if (!isSeeking && newT != null) {
                    currentTimeMillis.set(newT.toMillis());
                }
            });

            player.setOnReady(() -> {
                if (this.mediaPlayer != player) return;
                Duration dur = media.getDuration();
                if (dur != null && !dur.isUnknown()) {
                    double millis = dur.toMillis();
                    totalDurationMillis.set(millis);
                    if (track.getDurationMillis() <= 0) {
                        track.setDurationMillis(millis);
                    }
                }
                applyEqualizerToPlayer();
                player.setRate(playbackRate.get());
                if (pendingSeek != null) {
                    player.seek(pendingSeek);
                    pendingSeek = null;
                }
                if (autoPlay) {
                    player.setVolume(0);
                    player.play();
                    playing.set(true);
                    fadeVolume(0, computeTargetVolume(), null);
                } else {
                    player.setVolume(computeTargetVolume());
                    playing.set(false);
                }
            });

            player.setOnEndOfMedia(() -> {
                if (this.mediaPlayer != player) return;
                if (repeatMode.get() == RepeatMode.REPEAT_ONE) {
                    player.seek(Duration.ZERO);
                    player.play();
                } else {
                    next();
                }
            });

            player.setOnError(() -> {
                if (this.mediaPlayer != player) return;
                String msg = player.getError() != null ? player.getError().getMessage() : "Unsupported or unreadable audio file.";
                reportError("Playback error (" + track.getTitle() + "): " + msg);
                playing.set(false);
            });

            notifyStateChanged();
        } catch (Exception e) {
            reportError("Cannot play \"" + track.getTitle() + "\": " + e.getMessage());
            playing.set(false);
        }
    }

    private String resolveTrackUri(Track track) {
        if (track.isBundled() && track.getResourcePath() != null) {
            URL url = getClass().getResource(track.getResourcePath());
            if (url != null) {
                return url.toExternalForm();
            }
        }
        return track.getSourceUri();
    }

    private void stopAndDisposePlayer() {
        cancelFade();
        if (mediaPlayer != null) {
            try {
                mediaPlayer.setAudioSpectrumListener(null);
                mediaPlayer.stop();
                mediaPlayer.dispose();
            } catch (Exception ignored) {
            }
            mediaPlayer = null;
        }
    }

    private double computeTargetVolume() {
        if (muted.get()) return 0.0;
        double v = Math.max(0.0, Math.min(1.0, volume.get()));
        // Logarithmic-like perceptual volume curve
        return v * v;
    }

    private void applyEffectiveVolume() {
        if (mediaPlayer != null) {
            mediaPlayer.setVolume(computeTargetVolume());
        }
    }

    private void fadeVolume(double from, double to, Runnable onFinished) {
        cancelFade();
        if (mediaPlayer == null) {
            if (onFinished != null) onFinished.run();
            return;
        }
        fadeTimeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(mediaPlayer.volumeProperty(), from)),
                new KeyFrame(Duration.millis(FADE_DURATION_MS), new KeyValue(mediaPlayer.volumeProperty(), to))
        );
        fadeTimeline.setOnFinished(e -> {
            if (onFinished != null) onFinished.run();
        });
        fadeTimeline.play();
    }

    private void cancelFade() {
        if (fadeTimeline != null) {
            fadeTimeline.stop();
            fadeTimeline = null;
        }
    }

    private void reportError(String message) {
        if (errorHandler != null) {
            Platform.runLater(() -> errorHandler.accept(message));
        }
    }

    private void notifyStateChanged() {
        if (onStateChanged != null) {
            onStateChanged.run();
        }
    }

    public void shutdown() {
        stopAndDisposePlayer();
    }

    // --- Properties & Getters ---

    public Track getCurrentTrack() {
        return currentTrack.get();
    }

    public ReadOnlyObjectProperty<Track> currentTrackProperty() {
        return currentTrack;
    }

    public boolean isPlaying() {
        return playing.get();
    }

    public ReadOnlyBooleanProperty playingProperty() {
        return playing;
    }

    public ReadOnlyDoubleProperty currentTimeMillisProperty() {
        return currentTimeMillis;
    }

    public ReadOnlyDoubleProperty totalDurationMillisProperty() {
        return totalDurationMillis;
    }

    public DoubleProperty volumeProperty() {
        return volume;
    }

    public BooleanProperty mutedProperty() {
        return muted;
    }

    public DoubleProperty playbackRateProperty() {
        return playbackRate;
    }

    public BooleanProperty shuffleEnabledProperty() {
        return shuffleEnabled;
    }

    public ObjectProperty<RepeatMode> repeatModeProperty() {
        return repeatMode;
    }

    public BooleanProperty eqEnabledProperty() {
        return eqEnabled;
    }

    public ObservableList<Track> getQueue() {
        return queue;
    }

    public int getCurrentIndex() {
        return currentIndex;
    }
}
