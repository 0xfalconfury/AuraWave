package com.musicplayer.ui;

import com.musicplayer.model.Playlist;
import com.musicplayer.model.Track;
import com.musicplayer.service.LibraryScannerService;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Searchable, sortable track library table with album artwork thumbnails,
 * favorite toggles, and playlist/queue actions.
 */
public class TrackTableView extends VBox {

    public enum SortOption {
        TITLE("Title"),
        ARTIST("Artist"),
        DURATION("Duration"),
        DATE_ADDED("Date Added");

        private final String label;

        SortOption(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final Label titleLabel = new Label("All Songs");
    private final Label countLabel = new Label("0 tracks");
    private final TextField searchField = new TextField();
    private final ComboBox<SortOption> sortCombo = new ComboBox<>();
    private final Button sortDirBtn = new Button("↑");

    private final ObservableList<Track> backingTracks = FXCollections.observableArrayList();
    private final FilteredList<Track> filteredTracks = new FilteredList<>(backingTracks, t -> true);
    private final SortedList<Track> sortedTracks = new SortedList<>(filteredTracks);
    private final TableView<Track> tableView = new TableView<>(sortedTracks);

    private boolean sortAscending = true;
    private Track activeTrack;
    private Playlist currentPlaylistContext;

    private final BiConsumer<List<Track>, Integer> onPlayTracks;
    private final Consumer<Track> onToggleFavorite;
    private final Consumer<Track> onAddToQueue;
    private final Consumer<Track> onPlayNext;
    private final BiConsumer<Track, Playlist> onAddToPlaylist;
    private final BiConsumer<Track, Playlist> onRemoveFromPlaylist;
    private final Supplier<List<Playlist>> playlistsSupplier;

    public TrackTableView(
            BiConsumer<List<Track>, Integer> onPlayTracks,
            Consumer<Track> onToggleFavorite,
            Consumer<Track> onAddToQueue,
            Consumer<Track> onPlayNext,
            BiConsumer<Track, Playlist> onAddToPlaylist,
            BiConsumer<Track, Playlist> onRemoveFromPlaylist,
            Supplier<List<Playlist>> playlistsSupplier
    ) {
        this.onPlayTracks = onPlayTracks;
        this.onToggleFavorite = onToggleFavorite;
        this.onAddToQueue = onAddToQueue;
        this.onPlayNext = onPlayNext;
        this.onAddToPlaylist = onAddToPlaylist;
        this.onRemoveFromPlaylist = onRemoveFromPlaylist;
        this.playlistsSupplier = playlistsSupplier;

        setSpacing(16);
        setPadding(new Insets(24, 28, 20, 28));
        getStyleClass().add("content-view");

        // Header Row
        titleLabel.getStyleClass().add("view-title");
        countLabel.getStyleClass().add("view-subtitle");
        VBox titleBox = new VBox(2, titleLabel, countLabel);

        searchField.setPromptText("Search title, artist, or album...");
        searchField.setPrefWidth(260);
        searchField.getStyleClass().add("search-field");
        searchField.textProperty().addListener((obs, o, n) -> applyFilter(n));

        sortCombo.getItems().addAll(SortOption.values());
        sortCombo.setValue(SortOption.DATE_ADDED);
        sortCombo.getStyleClass().add("modern-combo");
        sortCombo.setOnAction(e -> applyComparator());

        sortDirBtn.getStyleClass().add("icon-button");
        sortDirBtn.setOnAction(e -> {
            sortAscending = !sortAscending;
            sortDirBtn.setText(sortAscending ? "↑" : "↓");
            applyComparator();
        });
        TransitionHelper.attachButtonFeedback(sortDirBtn);

        Button playAllBtn = new Button("▶  Play All");
        playAllBtn.getStyleClass().add("primary-button");
        playAllBtn.setOnAction(e -> {
            if (!sortedTracks.isEmpty() && onPlayTracks != null) {
                onPlayTracks.accept(List.copyOf(sortedTracks), 0);
            }
        });
        TransitionHelper.attachButtonFeedback(playAllBtn);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(12, titleBox, spacer, searchField, sortCombo, sortDirBtn, playAllBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        buildTable();
        VBox.setVgrow(tableView, Priority.ALWAYS);

        getChildren().addAll(header, tableView);
        applyComparator();
    }

    @SuppressWarnings("unchecked")
    private void buildTable() {
        tableView.getStyleClass().add("track-table");
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tableView.setPlaceholder(new Label("No tracks match your filter. Import files or load the Default Playlist."));

        TableColumn<Track, Track> indexCol = new TableColumn<>("#");
        indexCol.setMinWidth(46);
        indexCol.setMaxWidth(52);
        indexCol.setCellValueFactory(p -> new ReadOnlyObjectWrapper<>(p.getValue()));
        indexCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Track item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    getStyleClass().remove("playing-indicator-cell");
                } else {
                    boolean isCurrent = activeTrack != null && activeTrack.equals(item);
                    setText(isCurrent ? "▶" : String.valueOf(getIndex() + 1));
                    getStyleClass().remove("playing-indicator-cell");
                    if (isCurrent) {
                        getStyleClass().add("playing-indicator-cell");
                    }
                }
            }
        });

        TableColumn<Track, Track> titleCol = new TableColumn<>("Title");
        titleCol.setMinWidth(230);
        titleCol.setCellValueFactory(p -> new ReadOnlyObjectWrapper<>(p.getValue()));
        titleCol.setCellFactory(col -> new TableCell<>() {
            private final ImageView art = new ImageView();
            private final Label name = new Label();
            private final HBox box = new HBox(10, art, name);

            {
                art.setFitWidth(36);
                art.setFitHeight(36);
                art.setPreserveRatio(true);
                Rectangle clip = new Rectangle(36, 36);
                clip.setArcWidth(8);
                clip.setArcHeight(8);
                art.setClip(clip);
                name.getStyleClass().add("track-title-cell");
                box.setAlignment(Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(Track item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    if (item.getArtwork() == null) {
                        item.setArtwork(LibraryScannerService.generateFallbackArtwork(item, 96));
                    }
                    art.setImage(item.getArtwork());
                    name.setText(item.getTitle());
                    name.getStyleClass().remove("playing-title-accent");
                    if (activeTrack != null && activeTrack.equals(item)) {
                        name.getStyleClass().add("playing-title-accent");
                    }
                    setGraphic(box);
                }
            }
        });

        TableColumn<Track, String> artistCol = new TableColumn<>("Artist");
        artistCol.setMinWidth(150);
        artistCol.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().getArtist()));

        TableColumn<Track, String> albumCol = new TableColumn<>("Album");
        albumCol.setMinWidth(150);
        albumCol.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().getAlbum()));

        TableColumn<Track, String> durationCol = new TableColumn<>("Duration");
        durationCol.setMinWidth(76);
        durationCol.setMaxWidth(90);
        durationCol.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().getFormattedDuration()));

        TableColumn<Track, Track> favCol = new TableColumn<>("Fav");
        favCol.setMinWidth(56);
        favCol.setMaxWidth(64);
        favCol.setCellValueFactory(p -> new ReadOnlyObjectWrapper<>(p.getValue()));
        favCol.setCellFactory(col -> new TableCell<>() {
            private final Button heartBtn = new Button("♡");

            {
                heartBtn.getStyleClass().add("table-heart-btn");
                TransitionHelper.attachButtonFeedback(heartBtn);
                heartBtn.setOnAction(e -> {
                    Track t = getItem();
                    if (t != null && onToggleFavorite != null) {
                        onToggleFavorite.accept(t);
                        updateHeart(t);
                    }
                });
            }

            private void updateHeart(Track t) {
                heartBtn.setText(t.isFavorite() ? "♥" : "♡");
                heartBtn.getStyleClass().remove("heart-active");
                if (t.isFavorite()) {
                    heartBtn.getStyleClass().add("heart-active");
                }
            }

            @Override
            protected void updateItem(Track item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    updateHeart(item);
                    setGraphic(heartBtn);
                    setAlignment(Pos.CENTER);
                }
            }
        });

        tableView.getColumns().addAll(indexCol, titleCol, artistCol, albumCol, durationCol, favCol);

        tableView.setRowFactory(tv -> {
            TableRow<Track> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty() && onPlayTracks != null) {
                    int idx = sortedTracks.indexOf(row.getItem());
                    if (idx >= 0) {
                        onPlayTracks.accept(List.copyOf(sortedTracks), idx);
                    }
                }
            });

            row.setOnContextMenuRequested(e -> {
                Track track = row.getItem();
                if (track == null) return;
                ContextMenu menu = buildContextMenu(track);
                menu.show(row, e.getScreenX(), e.getScreenY());
            });
            return row;
        });
    }

    private ContextMenu buildContextMenu(Track track) {
        ContextMenu menu = new ContextMenu();

        MenuItem playNow = new MenuItem("▶  Play Now");
        playNow.setOnAction(e -> {
            int idx = sortedTracks.indexOf(track);
            if (idx >= 0 && onPlayTracks != null) {
                onPlayTracks.accept(List.copyOf(sortedTracks), idx);
            }
        });

        MenuItem playNext = new MenuItem("⏭  Play Next");
        playNext.setOnAction(e -> {
            if (onPlayNext != null) onPlayNext.accept(track);
        });

        MenuItem addToQueue = new MenuItem("+  Add to Queue");
        addToQueue.setOnAction(e -> {
            if (onAddToQueue != null) onAddToQueue.accept(track);
        });

        MenuItem toggleFav = new MenuItem(track.isFavorite() ? "♡  Remove from Favorites" : "♥  Add to Favorites");
        toggleFav.setOnAction(e -> {
            if (onToggleFavorite != null) onToggleFavorite.accept(track);
        });

        Menu addToPlMenu = new Menu("☰  Add to Playlist");
        if (playlistsSupplier != null) {
            List<Playlist> playlists = playlistsSupplier.get();
            if (playlists.isEmpty()) {
                MenuItem empty = new MenuItem("(No playlists)");
                empty.setDisable(true);
                addToPlMenu.getItems().add(empty);
            } else {
                for (Playlist pl : playlists) {
                    MenuItem plItem = new MenuItem(pl.getName());
                    plItem.setOnAction(e -> {
                        if (onAddToPlaylist != null) onAddToPlaylist.accept(track, pl);
                    });
                    addToPlMenu.getItems().add(plItem);
                }
            }
        }

        menu.getItems().addAll(playNow, playNext, addToQueue, toggleFav, addToPlMenu);

        if (currentPlaylistContext != null && onRemoveFromPlaylist != null) {
            MenuItem removeFromPl = new MenuItem("✕  Remove from \"" + currentPlaylistContext.getName() + "\"");
            removeFromPl.setOnAction(e -> onRemoveFromPlaylist.accept(track, currentPlaylistContext));
            menu.getItems().add(removeFromPl);
        }

        return menu;
    }

    public void setTracks(String title, List<Track> tracks, Playlist playlistContext) {
        this.currentPlaylistContext = playlistContext;
        titleLabel.setText(title);
        backingTracks.setAll(tracks);
        updateCountLabel();
        tableView.refresh();
    }

    public void setActiveTrack(Track activeTrack) {
        this.activeTrack = activeTrack;
        tableView.refresh();
    }

    public void refreshTable() {
        updateCountLabel();
        tableView.refresh();
    }

    private void applyFilter(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        filteredTracks.setPredicate(track -> {
            if (q.isEmpty()) return true;
            return track.getTitle().toLowerCase(Locale.ROOT).contains(q)
                    || track.getArtist().toLowerCase(Locale.ROOT).contains(q)
                    || track.getAlbum().toLowerCase(Locale.ROOT).contains(q);
        });
        updateCountLabel();
    }

    private void applyComparator() {
        SortOption opt = sortCombo.getValue();
        if (opt == null) opt = SortOption.DATE_ADDED;

        Comparator<Track> cmp = switch (opt) {
            case TITLE -> Comparator.comparing(t -> t.getTitle().toLowerCase(Locale.ROOT));
            case ARTIST -> Comparator.comparing(t -> t.getArtist().toLowerCase(Locale.ROOT));
            case DURATION -> Comparator.comparingDouble(Track::getDurationMillis);
            case DATE_ADDED -> Comparator.comparingLong(Track::getDateAdded);
        };
        if (!sortAscending) {
            cmp = cmp.reversed();
        }
        sortedTracks.setComparator(cmp);
    }

    private void updateCountLabel() {
        int count = sortedTracks.size();
        countLabel.setText(count + (count == 1 ? " track" : " tracks"));
    }
}
