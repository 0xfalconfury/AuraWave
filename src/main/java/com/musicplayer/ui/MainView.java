package com.musicplayer.ui;

import com.musicplayer.model.AppState;
import com.musicplayer.model.Playlist;
import com.musicplayer.model.Track;
import com.musicplayer.service.AudioPlayerService;
import com.musicplayer.service.DefaultAudioGenerator;
import com.musicplayer.service.LibraryScannerService;
import com.musicplayer.service.PersistenceService;
import javafx.animation.RotateTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.TextInputDialog;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Root application shell orchestrating the sidebar, library/playlist/equalizer/now-playing
 * views, slide-out queue drawer, bottom playback bar, mini-player mode, keyboard shortcuts,
 * theme switching, and state persistence.
 */
public class MainView extends StackPane {

    private final Stage stage;
    private final PersistenceService persistenceService = new PersistenceService();
    private final LibraryScannerService scannerService = new LibraryScannerService();
    private final AudioPlayerService playerService = new AudioPlayerService();

    private final AppState appState;
    private final Map<String, Track> tracksById = new LinkedHashMap<>();

    private final BorderPane fullShell = new BorderPane();
    private final StackPane contentStack = new StackPane();

    private final SidebarView sidebarView;
    private final TrackTableView trackTableView;
    private final EqualizerView equalizerView;
    private final NowPlayingBar nowPlayingBar;
    private final QueueDrawer queueDrawer;
    private final MiniPlayerView miniPlayerView;

    private final VBox playlistsView = new VBox(18);
    private final FlowPane playlistsGrid = new FlowPane(16, 16);

    private final VBox nowPlayingShowcase = new VBox(18);
    private final ImageView showcaseArtwork = new ImageView();
    private final RotateTransition showcaseRotation;
    private final Label showcaseTitle = new Label("No Track Selected");
    private final Label showcaseArtist = new Label("AuraWave Studio");
    private final Label showcaseAlbum = new Label("");
    private final VBox showcaseMeta = new VBox(6, showcaseTitle, showcaseArtist, showcaseAlbum);
    private final SpectrumVisualizer showcaseVisualizer = new SpectrumVisualizer(540, 120);

    private SidebarView.NavSection currentSection = SidebarView.NavSection.ALL_SONGS;
    private Playlist activePlaylist = null;
    private boolean queueOpen = false;
    private boolean miniMode = false;
    private double savedWidth = 1160;
    private double savedHeight = 740;

    public MainView(Stage stage) {
        this.stage = stage;
        this.appState = persistenceService.load();

        getStyleClass().add("root-shell");

        // Initialize UI components
        sidebarView = new SidebarView(
                this::navigateTo,
                this::handleImportFiles,
                this::handleScanFolder,
                this::handleLoadDefaultPlaylist,
                this::toggleTheme,
                this::toggleMiniPlayer
        );

        trackTableView = new TrackTableView(
                this::playTracks,
                this::toggleFavorite,
                this::addToQueue,
                this::playNext,
                this::addTrackToPlaylist,
                this::removeTrackFromPlaylist,
                appState::getPlaylists
        );

        equalizerView = new EqualizerView(playerService, this::saveState);

        nowPlayingBar = new NowPlayingBar(
                playerService,
                this::toggleFavorite,
                this::toggleQueueDrawer,
                () -> navigateTo(SidebarView.NavSection.NOW_PLAYING)
        );

        queueDrawer = new QueueDrawer(playerService, this::toggleQueueDrawer);
        miniPlayerView = new MiniPlayerView(playerService, this::toggleMiniPlayer);

        buildPlaylistsView();
        buildNowPlayingShowcase();
        showcaseRotation = TransitionHelper.createVinylRotation(showcaseArtwork);

        contentStack.getChildren().addAll(trackTableView, playlistsView, equalizerView, nowPlayingShowcase);

        fullShell.setLeft(sidebarView);
        fullShell.setCenter(contentStack);
        fullShell.setRight(queueDrawer);
        fullShell.setBottom(nowPlayingBar);

        getChildren().add(fullShell);

        configurePlayerCallbacks();
        restoreState();
        applyTheme();
        navigateTo(SidebarView.NavSection.ALL_SONGS);
    }

    private void configurePlayerCallbacks() {
        playerService.setSpectrumConsumer(magnitudes -> {
            nowPlayingBar.getVisualizer().updateMagnitudes(magnitudes);
            showcaseVisualizer.updateMagnitudes(magnitudes);
        });

        playerService.setErrorHandler(msg -> TransitionHelper.showToast(this, msg, true));
        playerService.setOnStateChanged(this::saveState);

        playerService.currentTrackProperty().addListener((obs, o, track) -> {
            trackTableView.setActiveTrack(track);
            updateShowcase(track);
            if (track != null) {
                appState.setLastPlayedTrackId(track.getId());
                saveState();
            }
        });

        playerService.playingProperty().addListener((obs, o, playing) -> {
            showcaseVisualizer.setPlaying(playing);
            if (playing) {
                showcaseRotation.play();
            } else {
                showcaseRotation.pause();
            }
        });

        playerService.volumeProperty().addListener((obs, o, v) -> saveState());
        playerService.playbackRateProperty().addListener((obs, o, r) -> saveState());
    }

    private void restoreState() {
        // Index saved tracks
        for (Track t : appState.getLibraryTracks()) {
            t.setFavorite(appState.getFavoriteTrackIds().contains(t.getId()));
            t.setArtwork(LibraryScannerService.generateFallbackArtwork(t, 160));
            tracksById.put(t.getId(), t);
            if (!t.isBundled()) {
                scannerService.extractMetadataAsync(t, updated -> trackTableView.refreshTable());
            }
        }

        // First launch: automatically seed bundled default tracks & Default Playlist
        if (tracksById.isEmpty()) {
            loadDefaultPlaylistInternal(false);
        }

        playerService.volumeProperty().set(appState.getVolume());
        playerService.mutedProperty().set(appState.isMuted());
        playerService.playbackRateProperty().set(appState.getPlaybackRate());
        nowPlayingBar.setSpeedSelection(appState.getPlaybackRate());
        playerService.setShuffleEnabled(appState.isShuffleEnabled());
        playerService.setRepeatMode(appState.getRepeatMode());

        equalizerView.loadState(appState.isEqEnabled(), appState.getEqPreset(), appState.getEqBandGains());

        // Load queue with library tracks and restore last-played track ready to play immediately
        List<Track> all = new ArrayList<>(tracksById.values());
        if (!all.isEmpty()) {
            Track target = tracksById.getOrDefault(appState.getLastPlayedTrackId(), all.get(0));
            int idx = Math.max(0, all.indexOf(target));
            playerService.getQueue().setAll(all);
            playerService.loadTrackWithoutPlaying(all.get(idx));
        }
    }

    public void attachKeyboardShortcuts(Scene scene) {
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            Node focusOwner = scene.getFocusOwner();
            boolean typingInInput = focusOwner instanceof TextInputControl;

            if (typingInInput) {
                return;
            }

            KeyCode code = event.getCode();
            switch (code) {
                case SPACE -> {
                    playerService.togglePlayPause();
                    event.consume();
                }
                case LEFT -> {
                    playerService.seekRelative(-5000);
                    event.consume();
                }
                case RIGHT -> {
                    playerService.seekRelative(5000);
                    event.consume();
                }
                case UP -> {
                    double v = Math.min(1.0, playerService.volumeProperty().get() + 0.05);
                    playerService.volumeProperty().set(v);
                    event.consume();
                }
                case DOWN -> {
                    double v = Math.max(0.0, playerService.volumeProperty().get() - 0.05);
                    playerService.volumeProperty().set(v);
                    event.consume();
                }
                case M -> {
                    playerService.toggleMute();
                    event.consume();
                }
                case N -> {
                    playerService.next();
                    event.consume();
                }
                case P -> {
                    playerService.previous();
                    event.consume();
                }
                case S -> {
                    playerService.toggleShuffle();
                    event.consume();
                }
                case R -> {
                    playerService.cycleRepeatMode();
                    event.consume();
                }
                default -> {
                }
            }
        });
    }

    // --- Navigation ---

    private void navigateTo(SidebarView.NavSection section) {
        this.currentSection = section;
        sidebarView.setActiveSection(section);

        switch (section) {
            case ALL_SONGS -> {
                activePlaylist = null;
                trackTableView.setTracks("All Songs", new ArrayList<>(tracksById.values()), null);
                TransitionHelper.switchView(contentStack, trackTableView);
            }
            case FAVORITES -> {
                activePlaylist = null;
                List<Track> favs = tracksById.values().stream().filter(Track::isFavorite).toList();
                trackTableView.setTracks("Favorites", favs, null);
                TransitionHelper.switchView(contentStack, trackTableView);
            }
            case PLAYLISTS -> {
                refreshPlaylistsGrid();
                TransitionHelper.switchView(contentStack, playlistsView);
            }
            case EQUALIZER -> TransitionHelper.switchView(contentStack, equalizerView);
            case NOW_PLAYING -> TransitionHelper.switchView(contentStack, nowPlayingShowcase);
        }
    }

    private void openPlaylist(Playlist playlist) {
        this.activePlaylist = playlist;
        List<Track> resolved = new ArrayList<>();
        for (String id : playlist.getTrackIds()) {
            Track t = tracksById.get(id);
            if (t != null) resolved.add(t);
        }
        trackTableView.setTracks("Playlist: " + playlist.getName(), resolved, playlist);
        TransitionHelper.switchView(contentStack, trackTableView);
    }

    // --- Playlists View ---

    private void buildPlaylistsView() {
        playlistsView.setPadding(new Insets(24, 28, 24, 28));
        playlistsView.getStyleClass().add("content-view");

        Label title = new Label("Playlists");
        title.getStyleClass().add("view-title");
        Label subtitle = new Label("Organize your tracks into custom collections");
        subtitle.getStyleClass().add("view-subtitle");
        VBox titleBox = new VBox(2, title, subtitle);

        Button createBtn = new Button("+  New Playlist");
        createBtn.getStyleClass().add("primary-button");
        createBtn.setOnAction(e -> handleCreatePlaylist());
        TransitionHelper.attachButtonFeedback(createBtn);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(12, titleBox, spacer, createBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        ScrollPane scrollPane = new ScrollPane(playlistsGrid);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        playlistsView.getChildren().addAll(header, scrollPane);
    }

    private void refreshPlaylistsGrid() {
        playlistsGrid.getChildren().clear();
        for (Playlist pl : appState.getPlaylists()) {
            VBox card = new VBox(10);
            card.setPrefWidth(240);
            card.getStyleClass().add("playlist-card");

            Label name = new Label(pl.getName());
            name.getStyleClass().add("track-title-cell");
            Label count = new Label(pl.getTrackIds().size() + " tracks" + (pl.isBuiltIn() ? "  •  Default" : ""));
            count.getStyleClass().add("view-subtitle");

            Button openBtn = new Button("Open");
            openBtn.getStyleClass().add("secondary-button");
            openBtn.setOnAction(e -> openPlaylist(pl));

            Button playBtn = new Button("▶ Play");
            playBtn.getStyleClass().add("primary-button");
            playBtn.setOnAction(e -> {
                List<Track> list = pl.getTrackIds().stream()
                        .map(tracksById::get)
                        .filter(java.util.Objects::nonNull)
                        .toList();
                if (!list.isEmpty()) {
                    playTracks(list, 0);
                } else {
                    TransitionHelper.showToast(this, "Playlist is empty.", false);
                }
            });

            HBox actions = new HBox(8, playBtn, openBtn);
            actions.setAlignment(Pos.CENTER_LEFT);

            if (!pl.isBuiltIn()) {
                Button renameBtn = new Button("✎");
                renameBtn.getStyleClass().add("icon-button");
                renameBtn.setOnAction(e -> handleRenamePlaylist(pl));

                Button deleteBtn = new Button("🗑");
                deleteBtn.getStyleClass().add("icon-button");
                deleteBtn.setOnAction(e -> handleDeletePlaylist(pl));

                Region sp = new Region();
                HBox.setHgrow(sp, Priority.ALWAYS);
                actions.getChildren().addAll(sp, renameBtn, deleteBtn);
            }

            card.getChildren().addAll(name, count, actions);
            card.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2) openPlaylist(pl);
            });
            playlistsGrid.getChildren().add(card);
        }
    }

    private void handleCreatePlaylist() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("New Playlist");
        dialog.setHeaderText("Create a custom playlist");
        dialog.setContentText("Playlist name:");
        Optional<String> result = dialog.showAndWait();
        result.map(String::trim).filter(s -> !s.isEmpty()).ifPresent(name -> {
            Playlist pl = new Playlist(UUID.randomUUID().toString(), name, false);
            appState.getPlaylists().add(pl);
            saveState();
            refreshPlaylistsGrid();
            TransitionHelper.showToast(this, "Created playlist \"" + name + "\"", false);
        });
    }

    private void handleRenamePlaylist(Playlist pl) {
        TextInputDialog dialog = new TextInputDialog(pl.getName());
        dialog.setTitle("Rename Playlist");
        dialog.setHeaderText("Rename \"" + pl.getName() + "\"");
        dialog.setContentText("New name:");
        Optional<String> result = dialog.showAndWait();
        result.map(String::trim).filter(s -> !s.isEmpty()).ifPresent(name -> {
            pl.setName(name);
            saveState();
            refreshPlaylistsGrid();
        });
    }

    private void handleDeletePlaylist(Playlist pl) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete playlist \"" + pl.getName() + "\"?", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                appState.getPlaylists().remove(pl);
                saveState();
                refreshPlaylistsGrid();
            }
        });
    }

    // --- Now Playing Showcase ---

    private void buildNowPlayingShowcase() {
        nowPlayingShowcase.setAlignment(Pos.CENTER);
        nowPlayingShowcase.setPadding(new Insets(30, 36, 26, 36));
        nowPlayingShowcase.getStyleClass().add("content-view");

        showcaseArtwork.setFitWidth(230);
        showcaseArtwork.setFitHeight(230);
        showcaseArtwork.setPreserveRatio(true);
        Circle clip = new Circle(115, 115, 115);
        showcaseArtwork.setClip(clip);

        StackPane artCard = new StackPane(showcaseArtwork);
        artCard.setPadding(new Insets(12));
        artCard.getStyleClass().add("card-surface");
        artCard.setMaxSize(258, 258);

        showcaseTitle.getStyleClass().add("showcase-title");
        showcaseArtist.getStyleClass().add("showcase-artist");
        showcaseAlbum.getStyleClass().add("showcase-album");
        showcaseMeta.setAlignment(Pos.CENTER);

        StackPane vizCard = new StackPane(showcaseVisualizer);
        vizCard.setPadding(new Insets(16, 22, 16, 22));
        vizCard.getStyleClass().add("card-surface");
        vizCard.setMaxWidth(600);

        nowPlayingShowcase.getChildren().addAll(artCard, showcaseMeta, vizCard);
    }

    private void updateShowcase(Track track) {
        if (track == null) {
            showcaseTitle.setText("No Track Selected");
            showcaseArtist.setText("AuraWave Studio");
            showcaseAlbum.setText("");
            showcaseArtwork.setImage(null);
        } else {
            showcaseTitle.setText(track.getTitle());
            showcaseArtist.setText(track.getArtist());
            showcaseAlbum.setText(track.getAlbum());
            if (track.getArtwork() == null) {
                track.setArtwork(LibraryScannerService.generateFallbackArtwork(track, 260));
            }
            showcaseArtwork.setImage(track.getArtwork());
            TransitionHelper.animateTrackSwitch(showcaseArtwork, showcaseMeta);
        }
    }

    // --- Import & Default Playlist ---

    private void handleImportFiles() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Import Audio Files");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Audio Files", "*.mp3", "*.wav", "*.m4a", "*.aac")
        );
        List<File> files = chooser.showOpenMultipleDialog(stage);
        if (files != null && !files.isEmpty()) {
            List<Track> imported = scannerService.importFiles(files, t -> {
                trackTableView.refreshTable();
                saveState();
            });
            addImportedTracks(imported);
        }
    }

    private void handleScanFolder() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Scan Music Folder");
        File dir = chooser.showDialog(stage);
        if (dir != null) {
            List<Track> imported = scannerService.scanDirectory(dir, t -> {
                trackTableView.refreshTable();
                saveState();
            });
            addImportedTracks(imported);
        }
    }

    private void addImportedTracks(List<Track> imported) {
        int addedCount = 0;
        for (Track t : imported) {
            boolean duplicate = tracksById.values().stream()
                    .anyMatch(existing -> existing.getSourceUri() != null && existing.getSourceUri().equals(t.getSourceUri()));
            if (!duplicate) {
                tracksById.put(t.getId(), t);
                appState.getLibraryTracks().add(t);
                addedCount++;
            }
        }
        saveState();
        refreshCurrentLibraryView();
        TransitionHelper.showToast(this,
                addedCount > 0 ? "Imported " + addedCount + " track(s)." : "No new audio tracks found.",
                false);
    }

    private void handleLoadDefaultPlaylist() {
        Playlist defaultPl = loadDefaultPlaylistInternal(true);
        openPlaylist(defaultPl);
        TransitionHelper.showToast(this, "Loaded \"" + defaultPl.getName() + "\" (3 tracks ready).", false);
    }

    private Playlist loadDefaultPlaylistInternal(boolean playFirstIfIdle) {
        List<Track> defaults = DefaultAudioGenerator.createDefaultTracks();
        for (Track dt : defaults) {
            Track existing = tracksById.get(dt.getId());
            if (existing == null) {
                dt.setFavorite(appState.getFavoriteTrackIds().contains(dt.getId()));
                dt.setArtwork(LibraryScannerService.generateFallbackArtwork(dt, 160));
                tracksById.put(dt.getId(), dt);
                appState.getLibraryTracks().add(dt);
            }
        }

        Playlist defaultPl = appState.getPlaylists().stream()
                .filter(p -> DefaultAudioGenerator.DEFAULT_PLAYLIST_ID.equals(p.getId()))
                .findFirst()
                .orElse(null);

        if (defaultPl == null) {
            defaultPl = DefaultAudioGenerator.createDefaultPlaylist();
            appState.getPlaylists().add(0, defaultPl);
        } else {
            for (Track dt : defaults) {
                defaultPl.addTrack(dt.getId());
            }
        }
        saveState();
        refreshCurrentLibraryView();

        if (playFirstIfIdle && playerService.getCurrentTrack() == null) {
            List<Track> list = defaultPl.getTrackIds().stream().map(tracksById::get).filter(java.util.Objects::nonNull).toList();
            if (!list.isEmpty()) {
                playerService.playQueue(list, 0);
            }
        }
        return defaultPl;
    }

    // --- Track & Queue Actions ---

    private void playTracks(List<Track> tracks, int startIndex) {
        playerService.playQueue(tracks, startIndex);
    }

    private void toggleFavorite(Track track) {
        if (track == null) return;
        boolean nextState = !track.isFavorite();
        track.setFavorite(nextState);
        if (nextState) {
            appState.getFavoriteTrackIds().add(track.getId());
        } else {
            appState.getFavoriteTrackIds().remove(track.getId());
        }
        saveState();
        nowPlayingBar.updateFavoriteButton(playerService.getCurrentTrack());
        refreshCurrentLibraryView();
    }

    private void addToQueue(Track track) {
        playerService.addToQueue(track);
        TransitionHelper.showToast(this, "Added \"" + track.getTitle() + "\" to queue", false);
    }

    private void playNext(Track track) {
        playerService.enqueueNext(track);
        TransitionHelper.showToast(this, "Playing \"" + track.getTitle() + "\" next", false);
    }

    private void addTrackToPlaylist(Track track, Playlist playlist) {
        playlist.addTrack(track.getId());
        saveState();
        TransitionHelper.showToast(this, "Added to \"" + playlist.getName() + "\"", false);
    }

    private void removeTrackFromPlaylist(Track track, Playlist playlist) {
        playlist.removeTrack(track.getId());
        saveState();
        if (activePlaylist != null && activePlaylist.equals(playlist)) {
            openPlaylist(playlist);
        }
    }

    private void refreshCurrentLibraryView() {
        if (currentSection == SidebarView.NavSection.ALL_SONGS) {
            trackTableView.setTracks("All Songs", new ArrayList<>(tracksById.values()), null);
        } else if (currentSection == SidebarView.NavSection.FAVORITES) {
            List<Track> favs = tracksById.values().stream().filter(Track::isFavorite).toList();
            trackTableView.setTracks("Favorites", favs, null);
        } else if (currentSection == SidebarView.NavSection.PLAYLISTS) {
            if (activePlaylist != null) {
                openPlaylist(activePlaylist);
            } else {
                refreshPlaylistsGrid();
            }
        }
    }

    // --- Drawer, Theme & Mini-Player ---

    private void toggleQueueDrawer() {
        queueOpen = !queueOpen;
        TransitionHelper.slideDrawer(queueDrawer, queueOpen, QueueDrawer.DRAWER_WIDTH);
    }

    private void toggleTheme() {
        appState.setDarkTheme(!appState.isDarkTheme());
        applyTheme();
        saveState();
    }

    private void applyTheme() {
        boolean dark = appState.isDarkTheme();
        getStyleClass().remove("light-theme");
        if (!dark) {
            getStyleClass().add("light-theme");
        }
        sidebarView.updateThemeLabel(dark);
        nowPlayingBar.setDarkTheme(dark);
        showcaseVisualizer.setDarkTheme(dark);
    }

    private void toggleMiniPlayer() {
        miniMode = !miniMode;
        if (miniMode) {
            savedWidth = stage.getWidth();
            savedHeight = stage.getHeight();
            getChildren().setAll(miniPlayerView);
            stage.setMinWidth(420);
            stage.setMinHeight(112);
            stage.setWidth(460);
            stage.setHeight(124);
        } else {
            getChildren().setAll(fullShell);
            stage.setMinWidth(920);
            stage.setMinHeight(620);
            stage.setWidth(Math.max(960, savedWidth));
            stage.setHeight(Math.max(660, savedHeight));
        }
    }

    private void saveState() {
        appState.setVolume(playerService.volumeProperty().get());
        appState.setMuted(playerService.mutedProperty().get());
        appState.setPlaybackRate(playerService.playbackRateProperty().get());
        appState.setShuffleEnabled(playerService.shuffleEnabledProperty().get());
        appState.setRepeatMode(playerService.repeatModeProperty().get());
        appState.setEqEnabled(playerService.eqEnabledProperty().get());
        appState.setEqPreset(equalizerView.getSelectedPreset());
        appState.setEqBandGains(playerService.getEqGains());
        persistenceService.save(appState);
    }

    public void shutdown() {
        saveState();
        nowPlayingBar.getVisualizer().stop();
        showcaseVisualizer.stop();
        playerService.shutdown();
    }
}
