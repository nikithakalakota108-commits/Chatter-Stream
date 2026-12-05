package com.chatterstream.controller;

import com.chatterstream.controller.component.IconFactory;
import com.chatterstream.util.AsyncExecutor;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controller for the Login screen with standard sign-in and one-click Demo Login.
 */
public class LoginController {
    @FXML
    private TextField identifierField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Button loginButton;
    @FXML
    private Button demoLoginButton;
    @FXML
    private Label errorLabel;

    private NavigationManager navigation;

    public void init(NavigationManager navigation) {
        this.navigation = navigation;
        if (demoLoginButton != null) {
            demoLoginButton.setGraphic(IconFactory.createColored(IconFactory.Icon.SPARKLE, 16, "#4F46E5"));
        }
        hideError();
    }

    @FXML
    private void handleLogin() {
        hideError();
        String identifier = identifierField.getText();
        String password = passwordField.getText();

        setBusy(true, "Signing in...");

        AsyncExecutor.runAsync(
                () -> navigation.getServices().getAuthService().login(identifier, password),
                user -> {
                    setBusy(false, "Sign In");
                    navigation.showMainApp();
                },
                err -> {
                    setBusy(false, "Sign In");
                    showError(err.getMessage());
                }
        );
    }

    @FXML
    private void handleDemoLogin() {
        hideError();
        loginButton.setDisable(true);
        demoLoginButton.setDisable(true);
        demoLoginButton.setText("Preparing Demo Workspace...");

        AsyncExecutor.runAsync(
                () -> navigation.getServices().getDemoDataSeeder().loginOrSeedDemoAccount(),
                user -> {
                    loginButton.setDisable(false);
                    demoLoginButton.setDisable(false);
                    demoLoginButton.setText("Continue with Demo Account");
                    navigation.showMainApp();
                },
                err -> {
                    loginButton.setDisable(false);
                    demoLoginButton.setDisable(false);
                    demoLoginButton.setText("Continue with Demo Account");
                    showError(err.getMessage());
                }
        );
    }

    @FXML
    private void handleGoToRegister() {
        navigation.showRegister();
    }

    private void setBusy(boolean busy, String loginText) {
        loginButton.setDisable(busy);
        if (demoLoginButton != null) {
            demoLoginButton.setDisable(busy);
        }
        loginButton.setText(loginText);
    }

    private void showError(String message) {
        errorLabel.setText(message != null ? message : "Unable to sign in.");
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
