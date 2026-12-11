package com.musicplayer.model;

/**
 * Playback repeat modes supported by the audio engine.
 */
public enum RepeatMode {
    OFF("Repeat Off"),
    REPEAT_ALL("Repeat All"),
    REPEAT_ONE("Repeat One");

    private final String displayName;

    RepeatMode(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public RepeatMode next() {
        RepeatMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
