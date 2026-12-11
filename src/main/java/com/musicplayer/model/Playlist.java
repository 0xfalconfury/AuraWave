package com.musicplayer.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a user-created or built-in playlist referencing track IDs.
 */
public class Playlist {
    private String id;
    private String name;
    private List<String> trackIds = new ArrayList<>();
    private boolean builtIn;

    public Playlist() {
        this.id = UUID.randomUUID().toString();
    }

    public Playlist(String id, String name, boolean builtIn) {
        this.id = id != null ? id : UUID.randomUUID().toString();
        this.name = name;
        this.builtIn = builtIn;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<String> getTrackIds() {
        if (trackIds == null) {
            trackIds = new ArrayList<>();
        }
        return trackIds;
    }

    public void setTrackIds(List<String> trackIds) {
        this.trackIds = trackIds != null ? trackIds : new ArrayList<>();
    }

    public boolean isBuiltIn() {
        return builtIn;
    }

    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

    public void addTrack(String trackId) {
        if (trackId != null && !getTrackIds().contains(trackId)) {
            getTrackIds().add(trackId);
        }
    }

    public void removeTrack(String trackId) {
        getTrackIds().remove(trackId);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Playlist playlist)) return false;
        return Objects.equals(id, playlist.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name;
    }
}
