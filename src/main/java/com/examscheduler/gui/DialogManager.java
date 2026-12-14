package com.examscheduler.gui;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;

public class DialogManager {

    public void showError(String title, String message) {
        showAlert(Alert.AlertType.ERROR, title, message);
    }

    public void showWarning(String title, String message) {
        showAlert(Alert.AlertType.WARNING, title, message);
    }

    public void showInformation(String title, String message) {
        showAlert(Alert.AlertType.INFORMATION, title, message);
    }

    public boolean showConfirmation(String title, String message) {

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        return alert.showAndWait()
                .filter(response -> response == ButtonType.OK)
                .isPresent();
    }

    private void showAlert(Alert.AlertType type,
                           String title,
                           String message) {

        Alert alert = new Alert(type);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}