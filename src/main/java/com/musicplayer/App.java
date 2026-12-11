package com.musicplayer;

import com.musicplayer.ui.MainView;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;

/**
 * Entry point for the AuraWave JavaFX Desktop Music Player.
 */
public class App extends Application {

    private MainView mainView;

    @Override
    public void start(Stage primaryStage) {
        mainView = new MainView(primaryStage);

        Scene scene = new Scene(mainView, 1160, 740);
        URL cssUrl = getClass().getResource("/styles.css");
        if (cssUrl != null) {
            scene.getStylesheets().add(cssUrl.toExternalForm());
        }
        mainView.attachKeyboardShortcuts(scene);

        primaryStage.setTitle("AuraWave — Desktop Music Player");
        primaryStage.setMinWidth(920);
        primaryStage.setMinHeight(620);
        primaryStage.setScene(scene);
        primaryStage.setOnCloseRequest(e -> mainView.shutdown());
        primaryStage.show();
    }

    @Override
    public void stop() {
        if (mainView != null) {
            mainView.shutdown();
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
