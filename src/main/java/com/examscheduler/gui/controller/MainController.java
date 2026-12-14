package com.examscheduler.gui.controller;

import com.examscheduler.gui.DialogManager;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

import java.io.IOException;

public class MainController {

    @FXML
    private StackPane contentArea;

    private final DialogManager dialogManager =
            new DialogManager();

    @FXML
    public void initialize() {
        showImportScreen();
    }

    @FXML
    public void showImportScreen() {
        loadScreen("import-view.fxml");
    }

    @FXML
    public void showConfigurationScreen() {
        loadScreen("configuration-view.fxml");
    }

    @FXML
    public void showGenerateScheduleScreen() {
        loadScreen("generate-view.fxml");
    }

    @FXML
    public void showScheduleScreen() {
        loadScreen("schedule-view.fxml");
    }

    @FXML
    public void showHelpScreen() {
        loadScreen("help-view.fxml");
    }

    @FXML
    public void exitApplication() {

        boolean confirmed = dialogManager.showConfirmation(
                "Exit Application",
                "Are you sure you want to exit?"
        );

        if (confirmed) {
            Platform.exit();
        }
    }

    private void loadScreen(String fileName) {

        try {
            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/" + fileName)
            );

            Parent view = loader.load();

            contentArea.getChildren().setAll(view);

        } catch (IOException | RuntimeException e) {

            dialogManager.showError(
                    "Navigation Error",
                    "Unable to load screen: " + fileName
            );
        }
    }
}