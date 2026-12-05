package com.chatterstream;

import com.chatterstream.controller.NavigationManager;
import com.chatterstream.service.ServiceContext;
import com.chatterstream.util.AsyncExecutor;
import javafx.application.Application;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.InputStream;

/**
 * Main JavaFX entry point for ChatterStream.
 */
public class Main extends Application {
    @Override
    public void start(Stage primaryStage) {
        ServiceContext services = ServiceContext.createDefault();
        NavigationManager navigation = new NavigationManager(primaryStage, services);

        primaryStage.setTitle("ChatterStream — Your Thoughts. Your Stream.");
        primaryStage.setMinWidth(1024);
        primaryStage.setMinHeight(680);

        try (InputStream iconStream = getClass().getResourceAsStream("/images/chatterstream-logo.png")) {
            if (iconStream != null) {
                primaryStage.getIcons().add(new Image(iconStream));
            }
        } catch (Exception ignored) {
        }

        navigation.showLogin();
        primaryStage.show();
    }

    @Override
    public void stop() {
        AsyncExecutor.shutdown();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
