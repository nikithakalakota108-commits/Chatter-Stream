package com.chatterstream.controller;

import com.chatterstream.controller.component.AvatarView;
import com.chatterstream.model.User;
import com.chatterstream.util.AsyncExecutor;
import com.chatterstream.util.ValidationUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;

/**
 * Controller for the Edit Profile screen.
 */
public class EditProfileController {
    private static final List<String> PRESET_COLORS = List.of(
            "#4F46E5", "#0EA5E9", "#10B981", "#F59E0B",
            "#EC4899", "#8B5CF6", "#14B8A6", "#EF4444"
    );

    @FXML
    private StackPane avatarPreviewContainer;
    @FXML
    private HBox colorSwatchesBox;
    @FXML
    private TextField fullNameField;
    @FXML
    private TextArea bioArea;
    @FXML
    private Label bioCountLabel;
    @FXML
    private Button saveButton;
    @FXML
    private Label errorLabel;
    @FXML
    private Label successLabel;

    private NavigationManager navigation;
    private final AvatarView previewAvatar = new AvatarView(76);
    private String selectedAvatarPath;
    private String selectedColor;
    private User currentUser;

    public void init(NavigationManager navigation) {
        this.navigation = navigation;
        this.currentUser = navigation.getServices().getSessionManager().getCurrentUser();
        this.selectedAvatarPath = currentUser.getAvatarPath();
        this.selectedColor = currentUser.getAvatarColor();

        fullNameField.setText(currentUser.getFullName());
        bioArea.setText(currentUser.getBio());
        avatarPreviewContainer.getChildren().setAll(previewAvatar);

        setupBioCounter();
        renderColorSwatches();
        refreshPreview();
        hideMessages();
    }

    private void setupBioCounter() {
        updateBioCount(bioArea.getText() != null ? bioArea.getText().length() : 0);
        bioArea.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal.length() > ValidationUtil.MAX_BIO_LENGTH) {
                bioArea.setText(newVal.substring(0, ValidationUtil.MAX_BIO_LENGTH));
                return;
            }
            updateBioCount(newVal.length());
        });
    }

    private void updateBioCount(int length) {
        bioCountLabel.setText(length + " / " + ValidationUtil.MAX_BIO_LENGTH);
    }

    private void renderColorSwatches() {
        colorSwatchesBox.getChildren().clear();
        for (String color : PRESET_COLORS) {
            Button swatch = new Button();
            swatch.setPrefSize(24, 24);
            swatch.setMinSize(24, 24);
            swatch.setMaxSize(24, 24);
            boolean selected = color.equalsIgnoreCase(selectedColor);
            swatch.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 999; -fx-cursor: hand;"
                    + (selected ? " -fx-border-color: #0F172A; -fx-border-width: 2.5; -fx-border-radius: 999;" : ""));
            swatch.setOnAction(e -> {
                selectedColor = color;
                renderColorSwatches();
                refreshPreview();
            });
            colorSwatchesBox.getChildren().add(swatch);
        }
    }

    private void refreshPreview() {
        String namePreview = fullNameField.getText() != null && !fullNameField.getText().isBlank()
                ? fullNameField.getText()
                : currentUser.getFullName();
        previewAvatar.configure(namePreview, currentUser.getUsername(), selectedAvatarPath, selectedColor);
    }

    @FXML
    private void handleChooseImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose Profile Image");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg", "*.gif")
        );
        File file = chooser.showOpenDialog(navigation.getStage());
        if (file != null) {
            selectedAvatarPath = file.getAbsolutePath();
            refreshPreview();
        }
    }

    @FXML
    private void handleRemoveImage() {
        selectedAvatarPath = null;
        refreshPreview();
    }

    @FXML
    private void handleSave() {
        hideMessages();
        saveButton.setDisable(true);
        saveButton.setText("Saving...");

        String fullName = fullNameField.getText();
        String bio = bioArea.getText();
        long userId = currentUser.getId();

        AsyncExecutor.runAsync(
                () -> navigation.getServices().getUserService()
                        .updateProfile(userId, fullName, bio, selectedAvatarPath, selectedColor),
                updated -> {
                    saveButton.setDisable(false);
                    saveButton.setText("Save Changes");
                    navigation.refreshSidebar();
                    navigation.openProfile(userId);
                },
                err -> {
                    saveButton.setDisable(false);
                    saveButton.setText("Save Changes");
                    showError(err.getMessage());
                }
        );
    }

    @FXML
    private void handleCancel() {
        navigation.openProfile(currentUser.getId());
    }

    private void showError(String message) {
        errorLabel.setText(message != null ? message : "Unable to update profile.");
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideMessages() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        successLabel.setVisible(false);
        successLabel.setManaged(false);
    }
}
