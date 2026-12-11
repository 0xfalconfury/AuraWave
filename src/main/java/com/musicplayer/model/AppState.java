package com.musicplayer.model;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Serializable application state persisted to ~/.javafx-music-player/state.json.
 */
public class AppState {
    private List<Track> libraryTracks = new ArrayList<>();
    private List<Playlist> playlists = new ArrayList<>();
    private Set<String> favoriteTrackIds = new HashSet<>();
    private double volume = 0.75;
    private boolean muted = false;
    private double playbackRate = 1.0;
    private String lastPlayedTrackId;
    private boolean darkTheme = true;
    private boolean shuffleEnabled = false;
    private RepeatMode repeatMode = RepeatMode.OFF;
    private boolean eqEnabled = true;
    private String eqPreset = "Flat";
    private double[] eqBandGains = new double[10];

    public List<Track> getLibraryTracks() {
        if (libraryTracks == null) libraryTracks = new ArrayList<>();
        return libraryTracks;
    }

    public void setLibraryTracks(List<Track> libraryTracks) {
        this.libraryTracks = libraryTracks != null ? libraryTracks : new ArrayList<>();
    }

    public List<Playlist> getPlaylists() {
        if (playlists == null) playlists = new ArrayList<>();
        return playlists;
    }

    public void setPlaylists(List<Playlist> playlists) {
        this.playlists = playlists != null ? playlists : new ArrayList<>();
    }

    public Set<String> getFavoriteTrackIds() {
        if (favoriteTrackIds == null) favoriteTrackIds = new HashSet<>();
        return favoriteTrackIds;
    }

    public void setFavoriteTrackIds(Set<String> favoriteTrackIds) {
        this.favoriteTrackIds = favoriteTrackIds != null ? favoriteTrackIds : new HashSet<>();
    }

    public double getVolume() {
        return volume;
    }

    public void setVolume(double volume) {
        this.volume = Math.max(0.0, Math.min(1.0, volume));
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public double getPlaybackRate() {
        return playbackRate;
    }

    public void setPlaybackRate(double playbackRate) {
        this.playbackRate = playbackRate;
    }

    public String getLastPlayedTrackId() {
        return lastPlayedTrackId;
    }

    public void setLastPlayedTrackId(String lastPlayedTrackId) {
        this.lastPlayedTrackId = lastPlayedTrackId;
    }

    public boolean isDarkTheme() {
        return darkTheme;
    }

    public void setDarkTheme(boolean darkTheme) {
        this.darkTheme = darkTheme;
    }

    public boolean isShuffleEnabled() {
        return shuffleEnabled;
    }

    public void setShuffleEnabled(boolean shuffleEnabled) {
        this.shuffleEnabled = shuffleEnabled;
    }

    public RepeatMode getRepeatMode() {
        return repeatMode != null ? repeatMode : RepeatMode.OFF;
    }

    public void setRepeatMode(RepeatMode repeatMode) {
        this.repeatMode = repeatMode != null ? repeatMode : RepeatMode.OFF;
    }

    public boolean isEqEnabled() {
        return eqEnabled;
    }

    public void setEqEnabled(boolean eqEnabled) {
        this.eqEnabled = eqEnabled;
    }

    public String getEqPreset() {
        return eqPreset != null ? eqPreset : "Flat";
    }

    public void setEqPreset(String eqPreset) {
        this.eqPreset = eqPreset;
    }

    public double[] getEqBandGains() {
        if (eqBandGains == null || eqBandGains.length != 10) {
            eqBandGains = new double[10];
        }
        return eqBandGains;
    }

    public void setEqBandGains(double[] eqBandGains) {
        if (eqBandGains != null && eqBandGains.length == 10) {
            this.eqBandGains = eqBandGains;
        }
    }
}
