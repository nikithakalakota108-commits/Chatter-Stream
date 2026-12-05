package com.chatterstream.controller;

import com.chatterstream.model.User;
import com.chatterstream.service.ServiceContext;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

/**
 * Single-stage navigation router managing scenes, center views, and themes.
 */
public class NavigationManager {
    private static final String LIGHT_CSS = "/css/styles.css";
    private static final String DARK_CSS = "/css/dark-theme.css";

    private final Stage stage;
    private final ServiceContext services;
    private Scene scene;
    private MainShellController mainShellController;

    public NavigationManager(Stage stage, ServiceContext services) {
        this.stage = stage;
        this.services = services;
    }

    public ServiceContext getServices() {
        return services;
    }

    public Stage getStage() {
        return stage;
    }

    public void showLogin() {
        mainShellController = null;
        LoginController controller = loadRoot("/fxml/login.fxml");
        controller.init(this);
        applyTheme("LIGHT");
    }

    public void showRegister() {
        mainShellController = null;
        RegisterController controller = loadRoot("/fxml/register.fxml");
        controller.init(this);
        applyTheme("LIGHT");
    }

    public void showMainApp() {
        FXMLLoader loader = createLoader("/fxml/main-shell.fxml");
        try {
            Parent root = loader.load();
            mainShellController = loader.getController();
            mainShellController.init(this);
            setSceneRoot(root);

            User current = services.getSessionManager().getCurrentUser();
            applyTheme(current != null ? current.getThemePreference() : "LIGHT");
            navigateTo(Screen.HOME);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load main shell FXML", e);
        }
    }

    public void navigateTo(Screen screen) {
        if (screen == Screen.LOGIN) {
            showLogin();
            return;
        }
        if (screen == Screen.REGISTER) {
            showRegister();
            return;
        }
        if (mainShellController == null) {
            showMainApp();
        }
        mainShellController.showScreen(screen, null, null);
    }

    public void openProfile(long userId) {
        ensureMainShell();
        mainShellController.showScreen(Screen.PROFILE, userId, null);
    }

    public void openEditProfile() {
        ensureMainShell();
        mainShellController.showScreen(Screen.EDIT_PROFILE, null, null);
    }

    public void openFollowers(long userId) {
        ensureMainShell();
        mainShellController.showScreen(Screen.FOLLOWERS, userId, null);
    }

    public void openFollowing(long userId) {
        ensureMainShell();
        mainShellController.showScreen(Screen.FOLLOWING, userId, null);
    }

    public void openExploreWithQuery(String query) {
        ensureMainShell();
        mainShellController.showScreen(Screen.EXPLORE, null, query);
    }

    public void refreshSidebar() {
        if (mainShellController != null) {
            mainShellController.refreshSidebarData();
        }
    }

    public void refreshUnreadBadge() {
        if (mainShellController != null) {
            mainShellController.refreshUnreadBadge();
        }
    }

    public void applyTheme(String themePreference) {
        if (scene == null) {
            return;
        }
        scene.getStylesheets().clear();
        URL lightUrl = getClass().getResource(LIGHT_CSS);
        if (lightUrl != null) {
            scene.getStylesheets().add(lightUrl.toExternalForm());
        }
        if ("DARK".equalsIgnoreCase(themePreference)) {
            URL darkUrl = getClass().getResource(DARK_CSS);
            if (darkUrl != null) {
                scene.getStylesheets().add(darkUrl.toExternalForm());
            }
        }
    }

    private void ensureMainShell() {
        if (mainShellController == null) {
            showMainApp();
        }
    }

    private <T> T loadRoot(String fxmlPath) {
        FXMLLoader loader = createLoader(fxmlPath);
        try {
            Parent root = loader.load();
            setSceneRoot(root);
            return loader.getController();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load FXML: " + fxmlPath, e);
        }
    }

    private void setSceneRoot(Parent root) {
        if (scene == null) {
            scene = new Scene(root, 1240, 800);
            stage.setScene(scene);
        } else {
            scene.setRoot(root);
        }
    }

    public FXMLLoader createLoader(String fxmlPath) {
        URL resource = getClass().getResource(fxmlPath);
        if (resource == null) {
            throw new IllegalStateException("FXML resource not found: " + fxmlPath);
        }
        return new FXMLLoader(resource);
    }
}
