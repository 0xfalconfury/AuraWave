package com.musicplayer.ui;

import com.musicplayer.service.AudioPlayerService;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * 10-band graphic equalizer view (-12dB to +12dB) with bypass toggle and presets.
 */
public class EqualizerView extends VBox {

    private final AudioPlayerService playerService;
    private final Slider[] bandSliders = new Slider[10];
    private final Label[] dbLabels = new Label[10];
    private final ToggleButton activeToggle = new ToggleButton("EQ Active");
    private final ComboBox<String> presetCombo = new ComboBox<>();
    private final Runnable onEqChanged;

    private boolean programmaticUpdate = false;

    public EqualizerView(AudioPlayerService playerService, Runnable onEqChanged) {
        this.playerService = playerService;
        this.onEqChanged = onEqChanged;

        setSpacing(20);
        setPadding(new Insets(24, 28, 24, 28));
        getStyleClass().add("content-view");

        // Header
        Label title = new Label("10-Band Audio Equalizer");
        title.getStyleClass().add("view-title");
        Label subtitle = new Label("Shape your sound across 10 frequency bands (-12 dB to +12 dB)");
        subtitle.getStyleClass().add("view-subtitle");
        VBox titleBox = new VBox(4, title, subtitle);

        activeToggle.setSelected(playerService.eqEnabledProperty().get());
        activeToggle.getStyleClass().add("accent-toggle");
        activeToggle.selectedProperty().addListener((obs, o, n) -> {
            activeToggle.setText(n ? "EQ Active" : "EQ Bypassed");
            playerService.setEqEnabled(n);
            setSlidersDisabled(!n);
            if (onEqChanged != null) onEqChanged.run();
        });

        presetCombo.getItems().addAll(AudioPlayerService.EQ_PRESETS.keySet());
        presetCombo.getItems().add("Custom");
        presetCombo.setValue("Flat");
        presetCombo.getStyleClass().add("modern-combo");
        presetCombo.setOnAction(e -> {
            if (programmaticUpdate) return;
            String selected = presetCombo.getValue();
            double[] presetGains = AudioPlayerService.EQ_PRESETS.get(selected);
            if (presetGains != null) {
                applyGainsToUiAndService(presetGains);
            }
        });

        Button resetBtn = new Button("Reset Flat");
        resetBtn.getStyleClass().add("secondary-button");
        resetBtn.setOnAction(e -> {
            presetCombo.setValue("Flat");
            applyGainsToUiAndService(AudioPlayerService.EQ_PRESETS.get("Flat"));
        });
        TransitionHelper.attachButtonFeedback(resetBtn);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox controlsRow = new HBox(12, titleBox, spacer, activeToggle, presetCombo, resetBtn);
        controlsRow.setAlignment(Pos.CENTER_LEFT);

        // Quick preset pills
        HBox presetPills = new HBox(8);
        presetPills.setAlignment(Pos.CENTER_LEFT);
        for (String presetName : AudioPlayerService.EQ_PRESETS.keySet()) {
            Button pill = new Button(presetName);
            pill.getStyleClass().add("preset-pill");
            pill.setOnAction(e -> {
                presetCombo.setValue(presetName);
                applyGainsToUiAndService(AudioPlayerService.EQ_PRESETS.get(presetName));
            });
            TransitionHelper.attachButtonFeedback(pill);
            presetPills.getChildren().add(pill);
        }

        // EQ Sliders Card
        HBox slidersBox = new HBox(14);
        slidersBox.setAlignment(Pos.CENTER);
        slidersBox.setPadding(new Insets(26, 22, 22, 22));
        slidersBox.getStyleClass().add("card-surface");
        VBox.setVgrow(slidersBox, Priority.ALWAYS);

        // dB scale column
        VBox scaleCol = new VBox();
        scaleCol.setAlignment(Pos.CENTER_RIGHT);
        scaleCol.setPadding(new Insets(24, 8, 24, 0));
        Label plus12 = new Label("+12 dB");
        Label zeroDb = new Label("0 dB");
        Label minus12 = new Label("-12 dB");
        plus12.getStyleClass().add("eq-scale-label");
        zeroDb.getStyleClass().add("eq-scale-label");
        minus12.getStyleClass().add("eq-scale-label");
        Region s1 = new Region();
        Region s2 = new Region();
        VBox.setVgrow(s1, Priority.ALWAYS);
        VBox.setVgrow(s2, Priority.ALWAYS);
        scaleCol.getChildren().addAll(plus12, s1, zeroDb, s2, minus12);
        slidersBox.getChildren().add(scaleCol);

        for (int i = 0; i < 10; i++) {
            final int bandIdx = i;
            Label dbLabel = new Label("0.0 dB");
            dbLabel.getStyleClass().add("eq-db-label");
            dbLabels[i] = dbLabel;

            Slider slider = new Slider(-12.0, 12.0, 0.0);
            slider.setOrientation(Orientation.VERTICAL);
            slider.setShowTickMarks(true);
            slider.setMajorTickUnit(6.0);
            slider.setMinorTickCount(1);
            slider.setPrefHeight(240);
            slider.getStyleClass().add("eq-slider");
            VBox.setVgrow(slider, Priority.ALWAYS);

            slider.valueProperty().addListener((obs, oldV, newV) -> {
                double val = Math.round(newV.doubleValue() * 10.0) / 10.0;
                dbLabel.setText(String.format("%+.1f dB", val));
                if (!programmaticUpdate) {
                    playerService.setEqBandGain(bandIdx, val);
                    presetCombo.setValue("Custom");
                    if (onEqChanged != null) onEqChanged.run();
                }
            });
            bandSliders[i] = slider;

            Label freqLabel = new Label(AudioPlayerService.EQ_LABELS[i]);
            freqLabel.getStyleClass().add("eq-freq-label");

            VBox bandCol = new VBox(10, dbLabel, slider, freqLabel);
            bandCol.setAlignment(Pos.CENTER);
            HBox.setHgrow(bandCol, Priority.ALWAYS);
            slidersBox.getChildren().add(bandCol);
        }

        getChildren().addAll(controlsRow, presetPills, slidersBox);
    }

    public void loadState(boolean enabled, String preset, double[] gains) {
        programmaticUpdate = true;
        try {
            activeToggle.setSelected(enabled);
            activeToggle.setText(enabled ? "EQ Active" : "EQ Bypassed");
            setSlidersDisabled(!enabled);

            if (gains != null && gains.length == 10) {
                for (int i = 0; i < 10; i++) {
                    bandSliders[i].setValue(gains[i]);
                    dbLabels[i].setText(String.format("%+.1f dB", gains[i]));
                }
                playerService.setEqBandGains(gains);
            }
            playerService.setEqEnabled(enabled);
            presetCombo.setValue(preset != null ? preset : "Flat");
        } finally {
            programmaticUpdate = false;
        }
    }

    public String getSelectedPreset() {
        return presetCombo.getValue();
    }

    private void applyGainsToUiAndService(double[] gains) {
        if (gains == null || gains.length != 10) return;
        programmaticUpdate = true;
        try {
            for (int i = 0; i < 10; i++) {
                bandSliders[i].setValue(gains[i]);
                dbLabels[i].setText(String.format("%+.1f dB", gains[i]));
            }
            playerService.setEqBandGains(gains);
        } finally {
            programmaticUpdate = false;
        }
        if (onEqChanged != null) onEqChanged.run();
    }

    private void setSlidersDisabled(boolean disabled) {
        for (Slider s : bandSliders) {
            s.setDisable(disabled);
        }
    }
}
