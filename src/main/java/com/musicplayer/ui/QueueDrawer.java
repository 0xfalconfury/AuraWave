package com.musicplayer.ui;

import com.musicplayer.model.Track;
import com.musicplayer.service.AudioPlayerService;
import com.musicplayer.service.LibraryScannerService;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

/**
 * Slide-out right-side Queue Drawer allowing users to inspect upcoming tracks,
 * reorder items up/down, remove individual tracks, or clear the queue.
 */
public class QueueDrawer extends VBox {

    public static final double DRAWER_WIDTH = 320.0;

    private final AudioPlayerService playerService;
    private final ListView<Track> queueListView = new ListView<>();
    private final Label countLabel = new Label("0 tracks in queue");

    public QueueDrawer(AudioPlayerService playerService, Runnable onClose) {
        this.playerService = playerService;

        setPrefWidth(DRAWER_WIDTH);
        setMinWidth(DRAWER_WIDTH);
        setMaxWidth(DRAWER_WIDTH);
        setSpacing(12);
        setPadding(new Insets(18, 16, 16, 16));
        getStyleClass().add("queue-drawer");

        // Header
        Label title = new Label("Play Queue");
        title.getStyleClass().add("drawer-title");
        countLabel.getStyleClass().add("view-subtitle");
        VBox titleBox = new VBox(2, title, countLabel);

        Button clearBtn = new Button("Clear");
        clearBtn.getStyleClass().add("secondary-button");
        clearBtn.setOnAction(e -> playerService.clearQueue());
        TransitionHelper.attachButtonFeedback(clearBtn);

        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().add("icon-button");
        closeBtn.setOnAction(e -> {
            if (onClose != null) onClose.run();
        });
        TransitionHelper.attachButtonFeedback(closeBtn);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(8, titleBox, spacer, clearBtn, closeBtn);
        header.setAlignment(Pos.CENTER_LEFT);

        queueListView.setItems(playerService.getQueue());
        queueListView.getStyleClass().add("queue-list");
        queueListView.setPlaceholder(new Label("Queue is empty"));
        VBox.setVgrow(queueListView, Priority.ALWAYS);

        queueListView.setCellFactory(lv -> new QueueCell());

        playerService.getQueue().addListener((ListChangeListener<Track>) c -> updateCount());
        playerService.currentTrackProperty().addListener((obs, o, n) -> queueListView.refresh());

        getChildren().addAll(header, queueListView);
        updateCount();

        // Hidden by default
        setVisible(false);
        setManaged(false);
    }

    private void updateCount() {
        int size = playerService.getQueue().size();
        countLabel.setText(size + (size == 1 ? " track in queue" : " tracks in queue"));
    }

    private class QueueCell extends ListCell<Track> {
        private final ImageView art = new ImageView();
        private final Label title = new Label();
        private final Label artist = new Label();
        private final VBox textBox = new VBox(2, title, artist);
        private final Button upBtn = new Button("↑");
        private final Button downBtn = new Button("↓");
        private final Button removeBtn = new Button("✕");
        private final HBox root = new HBox(10);

        QueueCell() {
            art.setFitWidth(36);
            art.setFitHeight(36);
            art.setPreserveRatio(true);
            Rectangle clip = new Rectangle(36, 36);
            clip.setArcWidth(8);
            clip.setArcHeight(8);
            art.setClip(clip);

            title.getStyleClass().add("queue-item-title");
            artist.getStyleClass().add("queue-item-artist");
            HBox.setHgrow(textBox, Priority.ALWAYS);
            textBox.setMaxWidth(145);

            upBtn.getStyleClass().add("queue-mini-btn");
            downBtn.getStyleClass().add("queue-mini-btn");
            removeBtn.getStyleClass().add("queue-mini-btn");

            upBtn.setOnAction(e -> {
                int idx = getIndex();
                if (idx > 0) playerService.moveQueueItem(idx, idx - 1);
            });
            downBtn.setOnAction(e -> {
                int idx = getIndex();
                if (idx >= 0 && idx < playerService.getQueue().size() - 1) {
                    playerService.moveQueueItem(idx, idx + 1);
                }
            });
            removeBtn.setOnAction(e -> {
                int idx = getIndex();
                if (idx >= 0) playerService.removeFromQueue(idx);
            });

            root.setAlignment(Pos.CENTER_LEFT);
            root.setPadding(new Insets(6, 6, 6, 6));
            root.getChildren().addAll(art, textBox, upBtn, downBtn, removeBtn);

            setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !isEmpty()) {
                    playerService.playTrackFromQueue(getIndex());
                }
            });
        }

        @Override
        protected void updateItem(Track item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setGraphic(null);
            } else {
                if (item.getArtwork() == null) {
                    item.setArtwork(LibraryScannerService.generateFallbackArtwork(item, 80));
                }
                art.setImage(item.getArtwork());
                title.setText(item.getTitle());
                artist.setText(item.getArtist());

                boolean isCurrent = getIndex() == playerService.getCurrentIndex();
                root.getStyleClass().remove("queue-item-active");
                if (isCurrent) {
                    root.getStyleClass().add("queue-item-active");
                }
                upBtn.setDisable(getIndex() <= 0);
                downBtn.setDisable(getIndex() >= playerService.getQueue().size() - 1);
                setGraphic(root);
            }
        }
    }
}
