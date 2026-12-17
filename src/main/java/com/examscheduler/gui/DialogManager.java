package com.examscheduler.gui;

import javafx.geometry.Rectangle2D;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TextArea;
import javafx.stage.Screen;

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

    // Display long help instructions in a scrollable dialog.

    public void showScrollableInformation(
            String title,
            String message) {

        Dialog<Void> dialog = new Dialog<>();

        dialog.setTitle(title);
        dialog.setHeaderText(null);
        dialog.setResizable(true);

        // Get the available screen area.
        Rectangle2D screenBounds =
                Screen.getPrimary().getVisualBounds();

        double dialogWidth = Math.min(
                650,
                screenBounds.getWidth() * 0.80
        );

        double dialogHeight = Math.min(
                550,
                screenBounds.getHeight() * 0.75
        );

        // Create a read-only, scrollable text area.
        TextArea textArea = new TextArea(message);

        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setMinSize(0, 0);
        textArea.setMaxSize(
                Double.MAX_VALUE,
                Double.MAX_VALUE
        );

        textArea.positionCaret(0);

        // Configure the dialog content and size.
        dialog.getDialogPane().setContent(textArea);

        dialog.getDialogPane().setPrefSize(
                dialogWidth,
                dialogHeight
        );

        // Keep the close button outside the scrollable area.
        dialog.getDialogPane()
                .getButtonTypes()
                .add(ButtonType.CLOSE);

        dialog.showAndWait();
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