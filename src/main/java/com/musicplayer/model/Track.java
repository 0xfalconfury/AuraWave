package com.musicplayer.model;

import javafx.scene.image.Image;

import java.util.Objects;
import java.util.UUID;

/**
 * Represents an audio track in the music library.
 */
public class Track {
    private String id;
    private String title;
    private String artist;
    private String album;
    private double durationMillis;
    private String sourceUri;
    private String resourcePath;
    private long dateAdded;
    private boolean favorite;
    private boolean bundled;
    private String artworkSeedColor;

    private transient Image artwork;

    public Track() {
        this.id = UUID.randomUUID().toString();
        this.dateAdded = System.currentTimeMillis();
    }

    public Track(String id, String title, String artist, String album, double durationMillis,
                 String sourceUri, String resourcePath, boolean bundled, String artworkSeedColor) {
        this.id = id != null ? id : UUID.randomUUID().toString();
        this.title = title;
        this.artist = artist;
        this.album = album;
        this.durationMillis = durationMillis;
        this.sourceUri = sourceUri;
        this.resourcePath = resourcePath;
        this.dateAdded = System.currentTimeMillis();
        this.bundled = bundled;
        this.artworkSeedColor = artworkSeedColor;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title != null && !title.isBlank() ? title : "Unknown Title";
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getArtist() {
        return artist != null && !artist.isBlank() ? artist : "Unknown Artist";
    }

    public void setArtist(String artist) {
        this.artist = artist;
    }

    public String getAlbum() {
        return album != null && !album.isBlank() ? album : "Unknown Album";
    }

    public void setAlbum(String album) {
        this.album = album;
    }

    public double getDurationMillis() {
        return durationMillis;
    }

    public void setDurationMillis(double durationMillis) {
        this.durationMillis = durationMillis;
    }

    public String getSourceUri() {
        return sourceUri;
    }

    public void setSourceUri(String sourceUri) {
        this.sourceUri = sourceUri;
    }

    public String getResourcePath() {
        return resourcePath;
    }

    public void setResourcePath(String resourcePath) {
        this.resourcePath = resourcePath;
    }

    public long getDateAdded() {
        return dateAdded;
    }

    public void setDateAdded(long dateAdded) {
        this.dateAdded = dateAdded;
    }

    public boolean isFavorite() {
        return favorite;
    }

    public void setFavorite(boolean favorite) {
        this.favorite = favorite;
    }

    public boolean isBundled() {
        return bundled;
    }

    public void setBundled(boolean bundled) {
        this.bundled = bundled;
    }

    public String getArtworkSeedColor() {
        return artworkSeedColor;
    }

    public void setArtworkSeedColor(String artworkSeedColor) {
        this.artworkSeedColor = artworkSeedColor;
    }

    public Image getArtwork() {
        return artwork;
    }

    public void setArtwork(Image artwork) {
        this.artwork = artwork;
    }

    public String getFormattedDuration() {
        return formatMillis(durationMillis);
    }

    public static String formatMillis(double millis) {
        if (millis <= 0 || Double.isNaN(millis) || Double.isInfinite(millis)) {
            return "00:00";
        }
        long totalSeconds = Math.round(millis / 1000.0);
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%02d:%02d", minutes, seconds);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Track track)) return false;
        return Objects.equals(id, track.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
