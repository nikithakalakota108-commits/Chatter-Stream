package com.chatterstream.controller;

import com.chatterstream.model.User;
import com.chatterstream.util.AsyncExecutor;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.RadioButton;

/**
 * Controller for the Settings screen.
 */
public class SettingsController {
    @FXML
    private RadioButton lightThemeRadio;
    @FXML
    private RadioButton darkThemeRadio;
    @FXML
    private CheckBox notificationsEnabledCheck;
    @FXML
    private Button savePreferencesButton;
    @FXML
    private PasswordField currentPasswordField;
    @FXML
    private PasswordField newPasswordField;
    @FXML
    private PasswordField confirmPasswordField;
    @FXML
    private Button changePasswordButton;
    @FXML
    private Label accountSummaryLabel;
    @FXML
    private Label databasePathLabel;
    @FXML
    private Label errorLabel;
    @FXML
    private Label successLabel;

    private NavigationManager navigation;

    public void init(NavigationManager navigation) {
        this.navigation = navigation;
        User current = navigation.getServices().getSessionManager().getCurrentUser();

        if ("DARK".equalsIgnoreCase(current.getThemePreference())) {
            darkThemeRadio.setSelected(true);
        } else {
            lightThemeRadio.setSelected(true);
        }
        notificationsEnabledCheck.setSelected(current.isNotificationsEnabled());
        accountSummaryLabel.setText("Signed in as " + current.getFullName()
                + " (@" + current.getUsername() + ") • " + current.getEmail());
        databasePathLabel.setText("SQLite Database: "
                + navigation.getServices().getDatabaseManager().getDatabasePath());

        hideMessages();
    }

    @FXML
    private void handleSavePreferences() {
        hideMessages();
        long userId = navigation.getServices().getSessionManager().getCurrentUserId();
        String theme = darkThemeRadio.isSelected() ? "DARK" : "LIGHT";
        boolean notify = notificationsEnabledCheck.isSelected();

        savePreferencesButton.setDisable(true);
        AsyncExecutor.runAsync(
                () -> navigation.getServices().getUserService().updateSettings(userId, theme, notify),
                updated -> {
                    savePreferencesButton.setDisable(false);
                    navigation.applyTheme(updated.getThemePreference());
                    showSuccess("Preferences saved.");
                },
                err -> {
                    savePreferencesButton.setDisable(false);
                    showError(err.getMessage());
                }
        );
    }

    @FXML
    private void handleChangePassword() {
        hideMessages();
        long userId = navigation.getServices().getSessionManager().getCurrentUserId();
        String currentPw = currentPasswordField.getText();
        String newPw = newPasswordField.getText();
        String confirmPw = confirmPasswordField.getText();

        changePasswordButton.setDisable(true);
        AsyncExecutor.runAsync(
                () -> navigation.getServices().getAuthService()
                        .changePassword(userId, currentPw, newPw, confirmPw),
                () -> {
                    changePasswordButton.setDisable(false);
                    currentPasswordField.clear();
                    newPasswordField.clear();
                    confirmPasswordField.clear();
                    showSuccess("Password updated successfully.");
                },
                err -> {
                    changePasswordButton.setDisable(false);
                    showError(err.getMessage());
                }
        );
    }

    private void showError(String message) {
        successLabel.setVisible(false);
        successLabel.setManaged(false);
        errorLabel.setText(message != null ? message : "Operation failed.");
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void showSuccess(String message) {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        successLabel.setText(message);
        successLabel.setVisible(true);
        successLabel.setManaged(true);
    }

    private void hideMessages() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        successLabel.setVisible(false);
        successLabel.setManaged(false);
    }
}
