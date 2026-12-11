package com.musicplayer.service;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.musicplayer.model.AppState;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persists and loads {@link AppState} from ~/.javafx-music-player/state.json.
 */
public class PersistenceService {

    private static final Path STATE_DIR = Path.of(System.getProperty("user.home"), ".javafx-music-player");
    private static final Path STATE_FILE = STATE_DIR.resolve("state.json");

    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .create();

    public AppState load() {
        if (!Files.exists(STATE_FILE)) {
            return new AppState();
        }
        try {
            String json = Files.readString(STATE_FILE, StandardCharsets.UTF_8);
            AppState state = gson.fromJson(json, AppState.class);
            return state != null ? state : new AppState();
        } catch (Exception e) {
            System.err.println("Failed to load state.json, starting fresh: " + e.getMessage());
            return new AppState();
        }
    }

    public void save(AppState state) {
        if (state == null) {
            return;
        }
        try {
            Files.createDirectories(STATE_DIR);
            String json = gson.toJson(state);
            Files.writeString(STATE_FILE, json, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Failed to save state.json: " + e.getMessage());
        }
    }

    public Path getStateFilePath() {
        return STATE_FILE;
    }
}
