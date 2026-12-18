package com.examscheduler.gui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.IOException;

public class ExamSchedulerApp extends Application {

    private Stage primaryStage;

    @Override
    public void start(Stage primaryStage) throws IOException {

        this.primaryStage = primaryStage;

        initializeApplication();
        loadMainWindow();
        configureWindow();

        primaryStage.show();
    }

    public void initializeApplication() {
        Platform.setImplicitExit(true);
    }

    public void loadMainWindow() throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/main-view.fxml")
        );

        Scene scene = new Scene(loader.load(), 1100, 750);

        scene.getStylesheets().add(
                getClass()
                        .getResource("/css/style.css")
                        .toExternalForm()
        );

        primaryStage.setScene(scene);
    }

    public void configureWindow() {

        primaryStage.setTitle("Exam Scheduler");
        primaryStage.getIcons().add(new Image(getClass().getResourceAsStream("/icons/app.png")));

        primaryStage.setMinWidth(900);
        primaryStage.setMinHeight(600);

        primaryStage.centerOnScreen();
    }

    public void closeApplication() {
        Platform.exit();
    }
}