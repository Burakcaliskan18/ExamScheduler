package com.examscheduler.gui;

import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class UserManualDialog {

    // Embedded user manual resource
    private static final String RESOURCE =
            "/help/user-manual.pdf";

    // Prevent unnecessary object creation
    private UserManualDialog() {
    }

    // Display the embedded PDF user manual
    public static void show() {

        Dialog<Void> dialog = new Dialog<>();

        dialog.setTitle("ExamScheduler - User Manual");
        dialog.setResizable(true);

        dialog.getDialogPane()
                .getButtonTypes()
                .add(ButtonType.CLOSE);

        // Adjust dialog dimensions to the available screen
        Rectangle2D bounds =
                Screen.getPrimary().getVisualBounds();

        dialog.getDialogPane().setPrefSize(
                Math.min(950, bounds.getWidth() * 0.85),
                Math.min(850, bounds.getHeight() * 0.80)
        );

        // Container for rendered PDF pages
        VBox pages = new VBox(
                14,
                new Label("Loading user manual...")
        );

        pages.setAlignment(Pos.TOP_CENTER);
        pages.setPadding(new Insets(8));
        pages.setMinWidth(0);

        // Enable scrolling through the manual
        ScrollPane scroll = new ScrollPane(pages);

        scroll.setFitToWidth(true);
        scroll.setMinSize(0, 0);

        dialog.getDialogPane().setContent(scroll);

        // Render PDF pages in a background task
        Task<List<Image>> task = new Task<>() {

            @Override
            protected List<Image> call() throws IOException {

                List<Image> images = new ArrayList<>();

                try (var stream =
                             UserManualDialog.class
                                     .getResourceAsStream(RESOURCE)) {

                    if (stream == null) {
                        throw new IOException(
                                "Missing resource " + RESOURCE
                        );
                    }

                    try (PDDocument pdf =
                                 Loader.loadPDF(stream.readAllBytes())) {

                        PDFRenderer renderer =
                                new PDFRenderer(pdf);

                        for (int i = 0;
                             i < pdf.getNumberOfPages();
                             i++) {

                            if (isCancelled()) {
                                return images;
                            }

                            ByteArrayOutputStream png =
                                    new ByteArrayOutputStream();

                            ImageIO.write(
                                    renderer.renderImageWithDPI(i, 144),
                                    "png",
                                    png
                            );

                            Image image = new Image(
                                    new ByteArrayInputStream(
                                            png.toByteArray()
                                    )
                            );

                            if (image.isError()) {
                                throw new IOException(
                                        "Cannot display page " + (i + 1),
                                        image.getException()
                                );
                            }

                            images.add(image);
                        }
                    }
                }

                if (images.isEmpty()) {
                    throw new IOException("Empty user manual");
                }

                return images;
            }
        };

        // Display all rendered pages after successful loading
        task.setOnSucceeded(event -> {

            pages.getChildren().clear();

            for (Image image : task.getValue()) {

                ImageView page = new ImageView(image);

                page.setPreserveRatio(true);

                page.fitWidthProperty().bind(
                        pages.widthProperty().subtract(16)
                );

                pages.getChildren().add(page);
            }

            scroll.setVvalue(0);
        });

        // Handle missing or unreadable PDF files
        task.setOnFailed(event -> {

            System.getLogger(UserManualDialog.class.getName())
                    .log(
                            System.Logger.Level.ERROR,
                            "Cannot load user manual",
                            task.getException()
                    );

            Label message = new Label(
                    "The user manual could not be opened. "
                            + "Close this window and use the "
                            + "individual Help topics."
            );

            message.setWrapText(true);

            pages.getChildren().setAll(message);
        });

        // Cancel loading if the dialog is closed
        dialog.setOnHidden(event -> task.cancel(false));

        // Start PDF rendering when the dialog opens
        dialog.setOnShown(event -> {

            Thread worker = new Thread(
                    task,
                    "user-manual-loader"
            );

            worker.setDaemon(true);
            worker.start();
        });

        dialog.showAndWait();
    }
}
