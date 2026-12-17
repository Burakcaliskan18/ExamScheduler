package com.examscheduler.gui;

import javafx.geometry.Rectangle2D;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TextArea;
import javafx.stage.Screen;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;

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

    public boolean showConfirmation(
            String title,
            String message) {

        Alert alert = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        alert.setTitle(title);
        alert.setHeaderText(null);

        configureAlertContent(alert, message);

        return alert.showAndWait()
                .filter(response -> response == ButtonType.OK)
                .isPresent();
    }

    // Configure wrapped and scrollable alert messages
// to prevent text truncation on smaller screens.
    private void configureAlertContent(
            Alert alert,
            String message) {

        Rectangle2D screenBounds =
                Screen.getPrimary().getVisualBounds();

        double contentWidth = Math.min(
                450,
                screenBounds.getWidth() * 0.60
        );

        double maxContentHeight = Math.min(
                300,
                screenBounds.getHeight() * 0.45
        );

        // Allow the message to wrap onto multiple lines.
        Label messageLabel = new Label(
                message == null ? "" : message
        );

        messageLabel.setWrapText(true);
        messageLabel.setMinWidth(0);
        messageLabel.setMaxWidth(Double.MAX_VALUE);
        messageLabel.setMinHeight(Region.USE_PREF_SIZE);
        messageLabel.setStyle(
                "-fx-text-fill: #1E293B;"
                        + "-fx-font-size: 14px;"
                        + "-fx-padding: 10 5 10 5;"
        );

        // Keep long messages accessible through scrolling.
        ScrollPane scrollPane = new ScrollPane(messageLabel);

        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        scrollPane.setVbarPolicy(
                ScrollPane.ScrollBarPolicy.AS_NEEDED
        );

        scrollPane.setPrefViewportWidth(contentWidth);
        scrollPane.setMaxHeight(maxContentHeight);
        scrollPane.setMinHeight(0);

        scrollPane.setStyle(
                "-fx-background-color: transparent;"
                        + "-fx-background: transparent;"
                        + "-fx-padding: 0;"
        );

        // Set the message area inside the existing alert.
        alert.getDialogPane().setContent(scrollPane);

        alert.setResizable(true);
    }
    private void showAlert(Alert.AlertType type,
                           String title,
                           String message) {

        Alert alert = new Alert(type);

        alert.setTitle(title);
        alert.setHeaderText(null);

        configureAlertContent(alert, message);

        alert.showAndWait();
    }
}