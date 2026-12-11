package com.musicplayer.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Left navigation sidebar with library views, import actions, default playlist loader,
 * theme toggle, and mini-player switch.
 */
public class SidebarView extends VBox {

    public enum NavSection {
        ALL_SONGS("All Songs", "♫"),
        FAVORITES("Favorites", "♥"),
        PLAYLISTS("Playlists", "☰"),
        EQUALIZER("Equalizer", "ılı"),
        NOW_PLAYING("Now Playing", "◎");

        private final String label;
        private final String icon;

        NavSection(String label, String icon) {
            this.label = label;
            this.icon = icon;
        }

        public String getLabel() {
            return label;
        }

        public String getIcon() {
            return icon;
        }
    }

    private final Map<NavSection, Button> navButtons = new EnumMap<>(NavSection.class);
    private final Button themeToggleBtn = new Button("☀ Light Mode");

    public SidebarView(
            Consumer<NavSection> onNavigate,
            Runnable onImportFiles,
            Runnable onScanFolder,
            Runnable onLoadDefaultPlaylist,
            Runnable onToggleTheme,
            Runnable onToggleMiniPlayer
    ) {
        setPrefWidth(230);
        setMinWidth(210);
        setMaxWidth(240);
        setSpacing(6);
        setPadding(new Insets(20, 14, 16, 14));
        getStyleClass().add("sidebar");

        // Brand Header
        Label logoIcon = new Label("◉");
        logoIcon.getStyleClass().add("brand-icon");
        Label brandTitle = new Label("AuraWave");
        brandTitle.getStyleClass().add("brand-title");
        Label brandSub = new Label("STUDIO PLAYER");
        brandSub.getStyleClass().add("brand-subtitle");
        VBox brandText = new VBox(0, brandTitle, brandSub);
        HBox brandBox = new HBox(10, logoIcon, brandText);
        brandBox.setAlignment(Pos.CENTER_LEFT);
        brandBox.setPadding(new Insets(0, 6, 14, 6));

        Label navHeader = new Label("LIBRARY");
        navHeader.getStyleClass().add("sidebar-section-label");

        VBox navList = new VBox(4);
        for (NavSection section : NavSection.values()) {
            Button btn = new Button(section.getIcon() + "   " + section.getLabel());
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setAlignment(Pos.CENTER_LEFT);
            btn.getStyleClass().add("nav-button");
            btn.setOnAction(e -> {
                setActiveSection(section);
                if (onNavigate != null) onNavigate.accept(section);
            });
            TransitionHelper.attachButtonFeedback(btn);
            navButtons.put(section, btn);
            navList.getChildren().add(btn);
        }

        Separator sep1 = new Separator();
        sep1.getStyleClass().add("sidebar-separator");

        Label actionsHeader = new Label("IMPORT & PRESETS");
        actionsHeader.getStyleClass().add("sidebar-section-label");

        Button importFilesBtn = createActionButton("+  Import Audio Files", "sidebar-action-btn");
        importFilesBtn.setOnAction(e -> {
            if (onImportFiles != null) onImportFiles.run();
        });

        Button scanFolderBtn = createActionButton("📁  Scan Music Folder", "sidebar-action-btn");
        scanFolderBtn.setOnAction(e -> {
            if (onScanFolder != null) onScanFolder.run();
        });

        Button loadDefaultBtn = createActionButton("♫  Load Default Playlist", "sidebar-default-btn");
        loadDefaultBtn.setOnAction(e -> {
            if (onLoadDefaultPlaylist != null) onLoadDefaultPlaylist.run();
        });

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Separator sep2 = new Separator();
        sep2.getStyleClass().add("sidebar-separator");

        themeToggleBtn.setMaxWidth(Double.MAX_VALUE);
        themeToggleBtn.setAlignment(Pos.CENTER_LEFT);
        themeToggleBtn.getStyleClass().add("sidebar-action-btn");
        themeToggleBtn.setOnAction(e -> {
            if (onToggleTheme != null) onToggleTheme.run();
        });
        TransitionHelper.attachButtonFeedback(themeToggleBtn);

        Button miniModeBtn = createActionButton("❐  Mini-Player Mode", "sidebar-action-btn");
        miniModeBtn.setOnAction(e -> {
            if (onToggleMiniPlayer != null) onToggleMiniPlayer.run();
        });

        getChildren().addAll(
                brandBox,
                navHeader,
                navList,
                sep1,
                actionsHeader,
                importFilesBtn,
                scanFolderBtn,
                loadDefaultBtn,
                spacer,
                sep2,
                themeToggleBtn,
                miniModeBtn
        );

        setActiveSection(NavSection.ALL_SONGS);
    }

    private Button createActionButton(String text, String styleClass) {
        Button btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.getStyleClass().add(styleClass);
        TransitionHelper.attachButtonFeedback(btn);
        return btn;
    }

    public void setActiveSection(NavSection active) {
        for (Map.Entry<NavSection, Button> entry : navButtons.entrySet()) {
            Button btn = entry.getValue();
            btn.getStyleClass().remove("nav-button-active");
            if (entry.getKey() == active) {
                btn.getStyleClass().add("nav-button-active");
            }
        }
    }

    public void updateThemeLabel(boolean darkTheme) {
        themeToggleBtn.setText(darkTheme ? "☀  Light Theme" : "☾  Dark Theme");
    }
}
