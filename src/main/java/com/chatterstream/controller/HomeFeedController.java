package com.chatterstream.controller;

import com.chatterstream.controller.component.AvatarView;
import com.chatterstream.controller.component.IconFactory;
import com.chatterstream.controller.component.PostCard;
import com.chatterstream.model.Post;
import com.chatterstream.model.User;
import com.chatterstream.util.AsyncExecutor;
import com.chatterstream.util.ValidationUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;

/**
 * Controller for the Home Dashboard center stream and text/photo/reel post composer.
 */
public class HomeFeedController {
    @FXML
    private StackPane composerAvatarContainer;
    @FXML
    private TextArea postInputArea;
    @FXML
    private StackPane imagePreviewContainer;
    @FXML
    private ImageView imagePreviewView;
    @FXML
    private Button removeImageButton;
    @FXML
    private HBox videoBadgeContainer;
    @FXML
    private Label videoBadgeTypeLabel;
    @FXML
    private Label selectedMediaNameLabel;
    @FXML
    private Button attachPhotoButton;
    @FXML
    private Button attachReelButton;
    @FXML
    private Label charCountLabel;
    @FXML
    private Button publishButton;
    @FXML
    private Button refreshButton;
    @FXML
    private VBox feedContainer;
    @FXML
    private Label errorLabel;

    private NavigationManager navigation;
    private final AvatarView composerAvatar = new AvatarView(42);
    private String selectedMediaPath;
    private Post.MediaType selectedMediaType = Post.MediaType.NONE;

    public void init(NavigationManager navigation) {
        this.navigation = navigation;
        User current = navigation.getServices().getSessionManager().getCurrentUser();
        composerAvatar.configure(current.getFullName(), current.getUsername(),
                current.getAvatarPath(), current.getAvatarColor());
        composerAvatarContainer.getChildren().setAll(composerAvatar);

        if (refreshButton != null) {
            refreshButton.setGraphic(IconFactory.create(IconFactory.Icon.REFRESH, 14, "action-icon"));
        }
        if (attachPhotoButton != null) {
            attachPhotoButton.setGraphic(IconFactory.create(IconFactory.Icon.IMAGE, 16, "action-icon"));
        }
        if (attachReelButton != null) {
            attachReelButton.setGraphic(IconFactory.create(IconFactory.Icon.REEL, 16, "action-icon"));
        }
        if (removeImageButton != null) {
            removeImageButton.setGraphic(IconFactory.createColored(IconFactory.Icon.CLOSE, 14, "#FFFFFF"));
        }

        setupCharacterCounter();
        loadFeed();
    }

    private void setupCharacterCounter() {
        updatePublishState();
        postInputArea.textProperty().addListener((obs, oldText, newText) -> {
            if (newText.length() > ValidationUtil.MAX_POST_LENGTH) {
                postInputArea.setText(newText.substring(0, ValidationUtil.MAX_POST_LENGTH));
                return;
            }
            int len = newText.length();
            charCountLabel.setText(len + " / " + ValidationUtil.MAX_POST_LENGTH);
            charCountLabel.getStyleClass().removeAll("counter-normal", "counter-warning", "counter-limit");
            if (len >= ValidationUtil.MAX_POST_LENGTH) {
                charCountLabel.getStyleClass().add("counter-limit");
            } else if (len >= 240) {
                charCountLabel.getStyleClass().add("counter-warning");
            } else {
                charCountLabel.getStyleClass().add("counter-normal");
            }
            updatePublishState();
        });
    }

    private void updatePublishState() {
        String text = postInputArea.getText();
        boolean hasText = text != null && !text.trim().isEmpty();
        boolean hasMedia = selectedMediaPath != null && !selectedMediaPath.isBlank();
        publishButton.setDisable(!hasText && !hasMedia);
    }

    @FXML
    private void handleAttachPhoto() {
        hideError();
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Attach Photo");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Photo Files", "*.png", "*.jpg", "*.jpeg", "*.webp", "*.gif")
        );
        File file = chooser.showOpenDialog(navigation.getStage());
        if (file == null) {
            return;
        }
        showVisualImagePreview(file, Post.MediaType.IMAGE);
    }

    @FXML
    private void handleAttachReel() {
        hideError();
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Attach Video or Animated Reel");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Video & Reel Files", "*.mp4", "*.m4v", "*.gif")
        );
        File file = chooser.showOpenDialog(navigation.getStage());
        if (file == null) {
            return;
        }
        String lower = file.getName().toLowerCase();
        if (lower.endsWith(".gif")) {
            showVisualImagePreview(file, Post.MediaType.REEL);
        } else {
            handleRemoveMedia();
            selectedMediaPath = file.getAbsolutePath();
            selectedMediaType = Post.MediaType.VIDEO;
            videoBadgeTypeLabel.setText("VIDEO");
            selectedMediaNameLabel.setText(file.getName());
            videoBadgeContainer.setVisible(true);
            videoBadgeContainer.setManaged(true);
            updatePublishState();
        }
    }

    private void showVisualImagePreview(File file, Post.MediaType mediaType) {
        Image image = new Image(file.toURI().toString(), 520, 340, true, true, false);
        if (image.isError()) {
            showError("Could not load selected media file.");
            return;
        }

        handleRemoveMedia();
        selectedMediaPath = file.getAbsolutePath();
        selectedMediaType = mediaType;

        imagePreviewView.setImage(image);
        imagePreviewView.setFitWidth(Math.min(520, Math.max(240, image.getWidth())));
        imagePreviewView.setFitHeight(Math.min(340, Math.max(160, image.getHeight())));

        Rectangle clip = new Rectangle();
        clip.setArcWidth(24);
        clip.setArcHeight(24);
        clip.widthProperty().bind(imagePreviewView.fitWidthProperty());
        clip.heightProperty().bind(imagePreviewView.fitHeightProperty());
        imagePreviewView.setClip(clip);

        imagePreviewContainer.setVisible(true);
        imagePreviewContainer.setManaged(true);
        updatePublishState();
    }

    @FXML
    private void handleRemoveMedia() {
        selectedMediaPath = null;
        selectedMediaType = Post.MediaType.NONE;
        imagePreviewView.setImage(null);
        imagePreviewContainer.setVisible(false);
        imagePreviewContainer.setManaged(false);
        videoBadgeContainer.setVisible(false);
        videoBadgeContainer.setManaged(false);
        updatePublishState();
    }

    @FXML
    private void handlePublish() {
        hideError();
        String content = postInputArea.getText();
        String mediaToAttach = selectedMediaPath;
        Post.MediaType mediaTypeToAttach = selectedMediaType;
        long currentUserId = navigation.getServices().getSessionManager().getCurrentUserId();

        publishButton.setDisable(true);
        publishButton.setText("Publishing...");

        AsyncExecutor.runAsync(
                () -> navigation.getServices().getPostService()
                        .createPost(currentUserId, content, mediaToAttach, mediaTypeToAttach),
                created -> {
                    postInputArea.clear();
                    handleRemoveMedia();
                    publishButton.setText("Publish");
                    updatePublishState();
                    loadFeed();
                    navigation.refreshSidebar();
                },
                err -> {
                    publishButton.setText("Publish");
                    updatePublishState();
                    showError(err.getMessage());
                }
        );
    }

    @FXML
    private void handleRefresh() {
        loadFeed();
        navigation.refreshSidebar();
    }

    private void loadFeed() {
        hideError();
        long currentUserId = navigation.getServices().getSessionManager().getCurrentUserId();
        AsyncExecutor.runAsync(
                () -> navigation.getServices().getPostService().getHomeFeed(currentUserId, 50, 0),
                posts -> renderFeed(posts, currentUserId),
                err -> showError(err.getMessage())
        );
    }

    private void renderFeed(List<Post> posts, long currentUserId) {
        feedContainer.getChildren().clear();
        if (posts.isEmpty()) {
            VBox emptyCard = new VBox(8);
            emptyCard.getStyleClass().add("card");
            Label title = new Label("Your stream is quiet");
            title.getStyleClass().add("section-title");
            Label desc = new Label("Publish a thought, photo, or reel above, or explore accounts to follow.");
            desc.getStyleClass().add("text-muted");
            Button exploreBtn = new Button("Explore ChatterStream");
            exploreBtn.getStyleClass().add("btn-outline-primary");
            exploreBtn.setOnAction(e -> navigation.navigateTo(Screen.EXPLORE));
            emptyCard.getChildren().addAll(title, desc, exploreBtn);
            feedContainer.getChildren().add(emptyCard);
            return;
        }

        for (Post post : posts) {
            PostCard card = new PostCard(
                    post,
                    navigation.getServices(),
                    currentUserId,
                    navigation::openProfile,
                    () -> {
                        loadFeed();
                        navigation.refreshSidebar();
                    },
                    this::showError
            );
            feedContainer.getChildren().add(card);
        }
    }

    private void showError(String message) {
        errorLabel.setText(message != null ? message : "An unexpected error occurred.");
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
