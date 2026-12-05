package com.chatterstream.controller;

import com.chatterstream.util.AsyncExecutor;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

/**
 * Controller for the Registration screen.
 */
public class RegisterController {
    @FXML
    private TextField fullNameField;
    @FXML
    private TextField usernameField;
    @FXML
    private TextField emailField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private Button registerButton;
    @FXML
    private Label errorLabel;

    private NavigationManager navigation;

    public void init(NavigationManager navigation) {
        this.navigation = navigation;
        hideError();
    }

    @FXML
    private void handleRegister() {
        hideError();
        String fullName = fullNameField.getText();
        String username = usernameField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();
        String confirm = confirmPasswordField.getText();

        registerButton.setDisable(true);
        registerButton.setText("Creating account...");

        AsyncExecutor.runAsync(
                () -> navigation.getServices().getAuthService()
                        .register(username, email, fullName, password, confirm),
                user -> {
                    registerButton.setDisable(false);
                    registerButton.setText("Create Account");
                    navigation.showMainApp();
                },
                err -> {
                    registerButton.setDisable(false);
                    registerButton.setText("Create Account");
                    showError(err.getMessage());
                }
        );
    }

    @FXML
    private void handleGoToLogin() {
        navigation.showLogin();
    }

    private void showError(String message) {
        errorLabel.setText(message != null ? message : "Registration failed.");
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
