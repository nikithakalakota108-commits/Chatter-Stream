package com.chatterstream.controller.component;

import com.chatterstream.model.Comment;
import com.chatterstream.model.Post;
import com.chatterstream.service.ServiceContext;
import com.chatterstream.util.AsyncExecutor;
import com.chatterstream.util.MediaStorageUtil;
import com.chatterstream.util.TimeFormatter;
import com.chatterstream.util.ValidationUtil;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.io.File;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Reusable post card supporting text, photos, animated reels, and inline video playback.
 */
public class PostCard extends VBox {
    private static final double MAX_FEED_MEDIA_WIDTH = 540;
    private static final double MAX_FEED_MEDIA_HEIGHT = 390;

    private final ServiceContext services;
    private final long currentUserId;
    private final Consumer<Long> onOpenProfile;
    private final Runnable onPostMutated;
    private final Consumer<String> onError;

    private Post post;
    private MediaPlayer activeMediaPlayer;

    private final Label contentLabel = new Label();
    private final StackPane mediaContainer = new StackPane();
    private final Label editedLabel = new Label("Edited");
    private final Button likeButton = new Button();
    private final Button commentButton = new Button();
    private final VBox bodyContainer = new VBox(10);
    private final VBox commentsContainer = new VBox(10);
    private final VBox commentsListBox = new VBox(8);
    private final TextField commentInput = new TextField();
    private final Button sendCommentButton = new Button("Reply");
    private boolean commentsExpanded = false;

    public PostCard(Post post,
                    ServiceContext services,
                    long currentUserId,
                    Consumer<Long> onOpenProfile,
                    Runnable onPostMutated,
                    Consumer<String> onError) {
        this.post = post;
        this.services = services;
        this.currentUserId = currentUserId;
        this.onOpenProfile = onOpenProfile;
        this.onPostMutated = onPostMutated;
        this.onError = onError;

        getStyleClass().add("post-card");
        setSpacing(10);
        buildLayout();
        bindPost();
    }

    private void buildLayout() {
        AvatarView avatar = new AvatarView(44);
        avatar.configure(post.getAuthorFullName(), post.getAuthorUsername(),
                post.getAuthorAvatarPath(), post.getAuthorAvatarColor());
        avatar.setStyle(avatar.getStyle() + " -fx-cursor: hand;");
        avatar.setOnMouseClicked(e -> onOpenProfile.accept(post.getUserId()));

        Label nameLabel = new Label(post.getAuthorFullName());
        nameLabel.getStyleClass().add("author-name");
        nameLabel.setOnMouseClicked(e -> onOpenProfile.accept(post.getUserId()));

        Label handleLabel = new Label("@" + post.getAuthorUsername());
        handleLabel.getStyleClass().addAll("text-muted", "text-small");
        handleLabel.setStyle("-fx-cursor: hand;");
        handleLabel.setOnMouseClicked(e -> onOpenProfile.accept(post.getUserId()));

        Label dotLabel = new Label("·");
        dotLabel.getStyleClass().addAll("text-muted", "text-small");

        Label timeLabel = new Label(TimeFormatter.formatRelative(post.getCreatedAt()));
        timeLabel.getStyleClass().addAll("text-muted", "text-small");
        timeLabel.setTooltip(new Tooltip(TimeFormatter.formatFull(post.getCreatedAt())));

        editedLabel.getStyleClass().add("edited-pill");

        HBox authorMeta = new HBox(6, nameLabel, handleLabel, dotLabel, timeLabel, editedLabel);
        authorMeta.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox headerRow = new HBox(12, avatar, authorMeta, spacer);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        if (post.getUserId() == currentUserId) {
            MenuItem editItem = new MenuItem("Edit post");
            editItem.setGraphic(IconFactory.create(IconFactory.Icon.EDIT, 14, "action-icon"));
            editItem.setOnAction(e -> enterEditMode());

            MenuItem deleteItem = new MenuItem("Delete post");
            deleteItem.setGraphic(IconFactory.createColored(IconFactory.Icon.TRASH, 14, "#EF4444"));
            deleteItem.setOnAction(e -> confirmAndDeletePost());

            MenuButton moreButton = new MenuButton();
            moreButton.setGraphic(IconFactory.create(IconFactory.Icon.MORE, 18, "action-icon"));
            moreButton.getStyleClass().add("more-menu-btn");
            moreButton.getItems().addAll(editItem, deleteItem);
            headerRow.getChildren().add(moreButton);
        }

        contentLabel.setWrapText(true);
        contentLabel.getStyleClass().add("post-body");

        mediaContainer.setMaxWidth(MAX_FEED_MEDIA_WIDTH);
        mediaContainer.setAlignment(Pos.CENTER);

        bodyContainer.getChildren().setAll(contentLabel, mediaContainer);
        bodyContainer.setPadding(new Insets(0, 0, 2, 56));

        Region divider = new Region();
        divider.getStyleClass().add("composer-divider");
        VBox.setMargin(divider, new Insets(4, 0, 0, 56));

        likeButton.setOnAction(e -> handleToggleLike());
        commentButton.getStyleClass().add("btn-action");
        commentButton.setGraphic(IconFactory.create(IconFactory.Icon.COMMENT, 16, "action-icon"));
        commentButton.setOnAction(e -> toggleComments());

        HBox actionRow = new HBox(14, likeButton, commentButton);
        actionRow.setAlignment(Pos.CENTER_LEFT);
        actionRow.setPadding(new Insets(2, 0, 0, 48));

        commentsContainer.getStyleClass().add("comment-box");
        commentsContainer.setVisible(false);
        commentsContainer.setManaged(false);
        VBox.setMargin(commentsContainer, new Insets(6, 0, 0, 56));

        commentInput.setPromptText("Write a reply (max 280 chars)...");
        HBox.setHgrow(commentInput, Priority.ALWAYS);
        commentInput.setOnAction(e -> handleAddComment());

        sendCommentButton.getStyleClass().add("btn-primary");
        sendCommentButton.setOnAction(e -> handleAddComment());

        HBox commentForm = new HBox(8, commentInput, sendCommentButton);
        commentForm.setAlignment(Pos.CENTER_LEFT);

        commentsContainer.getChildren().addAll(commentsListBox, commentForm);

        getChildren().addAll(headerRow, bodyContainer, divider, actionRow, commentsContainer);
    }

    private void bindPost() {
        String text = post.getContent();
        boolean hasText = text != null && !text.isBlank();
        contentLabel.setText(hasText ? text : "");
        contentLabel.setVisible(hasText);
        contentLabel.setManaged(hasText);

        bindMedia();

        editedLabel.setVisible(post.isEdited());
        editedLabel.setManaged(post.isEdited());

        likeButton.getStyleClass().removeAll("btn-action", "btn-like-hover", "btn-like-active");
        if (post.isLikedByCurrentUser()) {
            likeButton.getStyleClass().add("btn-like-active");
            likeButton.setGraphic(IconFactory.create(IconFactory.Icon.HEART_FILLED, 16, "action-icon"));
        } else {
            likeButton.getStyleClass().addAll("btn-action", "btn-like-hover");
            likeButton.setGraphic(IconFactory.create(IconFactory.Icon.HEART_OUTLINE, 16, "action-icon"));
        }
        likeButton.setText(String.valueOf(post.getLikeCount()));
        commentButton.setText(String.valueOf(post.getCommentCount()));
    }

    private void disposeMediaPlayer() {
        if (activeMediaPlayer != null) {
            try {
                activeMediaPlayer.stop();
                activeMediaPlayer.dispose();
            } catch (Exception ignored) {
            }
            activeMediaPlayer = null;
        }
    }

    private void bindMedia() {
        disposeMediaPlayer();
        mediaContainer.getChildren().clear();

        String path = post.getImagePath();
        if (path == null || path.isBlank()) {
            hideMediaContainer();
            return;
        }
        File file = new File(path);
        if (!file.exists() || !file.isFile()) {
            hideMediaContainer();
            return;
        }

        Post.MediaType type = MediaStorageUtil.resolveMediaType(path, post.getMediaType());
        if (type == Post.MediaType.VIDEO) {
            renderVideoCard(file);
        } else {
            renderImageOrReelCard(file, type == Post.MediaType.REEL);
        }
    }

    private void hideMediaContainer() {
        mediaContainer.setVisible(false);
        mediaContainer.setManaged(false);
    }

    private void renderImageOrReelCard(File file, boolean isReel) {
        Image img = new Image(file.toURI().toString(), MAX_FEED_MEDIA_WIDTH * 1.5,
                MAX_FEED_MEDIA_HEIGHT * 1.5, true, true, false);
        if (img.isError()) {
            hideMediaContainer();
            return;
        }

        double[] dims = fitDimensions(img.getWidth(), img.getHeight(),
                MAX_FEED_MEDIA_WIDTH, MAX_FEED_MEDIA_HEIGHT);
        ImageView imageView = new ImageView(img);
        imageView.setPreserveRatio(true);
        imageView.setSmooth(true);
        imageView.setFitWidth(dims[0]);
        imageView.setFitHeight(dims[1]);

        Rectangle clip = new Rectangle(dims[0], dims[1]);
        clip.setArcWidth(26);
        clip.setArcHeight(26);
        imageView.setClip(clip);

        StackPane frame = new StackPane(imageView);
        frame.getStyleClass().add("post-image-frame");
        frame.setMaxWidth(dims[0]);
        frame.setOnMouseClicked(e -> openImageLightbox(file, isReel));

        if (isReel) {
            HBox badgeContent = new HBox(5,
                    IconFactory.createColored(IconFactory.Icon.REEL, 12, "#FFFFFF"),
                    new Label("REEL"));
            badgeContent.setAlignment(Pos.CENTER);
            ((Label) badgeContent.getChildren().get(1)).setStyle("-fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-font-size: 11px;");
            badgeContent.getStyleClass().add("reel-badge");
            badgeContent.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);

            StackPane.setAlignment(badgeContent, Pos.TOP_LEFT);
            StackPane.setMargin(badgeContent, new Insets(12));
            frame.getChildren().add(badgeContent);
        }

        mediaContainer.getChildren().setAll(frame);
        mediaContainer.setMaxWidth(dims[0]);
        mediaContainer.setVisible(true);
        mediaContainer.setManaged(true);
    }

    private void renderVideoCard(File file) {
        try {
            Media media = new Media(file.toURI().toString());
            MediaPlayer player = new MediaPlayer(media);
            player.setCycleCount(MediaPlayer.INDEFINITE);
            player.setMute(false);
            this.activeMediaPlayer = player;

            MediaView mediaView = new MediaView(player);
            mediaView.setPreserveRatio(true);
            mediaView.setFitWidth(MAX_FEED_MEDIA_WIDTH);
            mediaView.setFitHeight(320);

            Button playPauseBtn = new Button("Play");
            playPauseBtn.setGraphic(IconFactory.createColored(IconFactory.Icon.PLAY, 14, "#FFFFFF"));
            playPauseBtn.setStyle("-fx-background-color: rgba(255,255,255,0.18); -fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-background-radius: 999; -fx-padding: 5 12 5 12; -fx-cursor: hand;");

            Button muteBtn = new Button("Mute");
            muteBtn.setStyle("-fx-background-color: rgba(255,255,255,0.14); -fx-text-fill: #E2E8F0; -fx-font-weight: bold; -fx-background-radius: 999; -fx-padding: 5 12 5 12; -fx-cursor: hand;");

            Label videoBadge = new Label("VIDEO");
            videoBadge.getStyleClass().add("video-badge");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            HBox controls = new HBox(8, playPauseBtn, muteBtn, spacer, videoBadge);
            controls.setAlignment(Pos.CENTER_LEFT);
            controls.getStyleClass().add("video-controls-bar");

            playPauseBtn.setOnAction(e -> {
                if (player.getStatus() == MediaPlayer.Status.PLAYING) {
                    player.pause();
                    playPauseBtn.setText("Play");
                    playPauseBtn.setGraphic(IconFactory.createColored(IconFactory.Icon.PLAY, 14, "#FFFFFF"));
                } else {
                    player.play();
                    playPauseBtn.setText("Pause");
                    playPauseBtn.setGraphic(IconFactory.createColored(IconFactory.Icon.PAUSE, 14, "#FFFFFF"));
                }
            });

            muteBtn.setOnAction(e -> {
                boolean nextMute = !player.isMute();
                player.setMute(nextMute);
                muteBtn.setText(nextMute ? "Unmute" : "Mute");
            });

            VBox videoBox = new VBox(0, mediaView, controls);
            videoBox.setAlignment(Pos.CENTER);
            videoBox.setStyle("-fx-background-color: #090D16; -fx-background-radius: 14; -fx-border-color: #1E293B; -fx-border-radius: 14;");
            videoBox.setMaxWidth(MAX_FEED_MEDIA_WIDTH);

            player.setOnError(() -> renderFallbackVideoTile(file));

            mediaContainer.getChildren().setAll(videoBox);
            mediaContainer.setMaxWidth(MAX_FEED_MEDIA_WIDTH);
            mediaContainer.setVisible(true);
            mediaContainer.setManaged(true);
        } catch (Throwable unsupportedCodecOrPlatform) {
            renderFallbackVideoTile(file);
        }
    }

    private void renderFallbackVideoTile(File file) {
        Label badge = new Label("VIDEO CLIP");
        badge.getStyleClass().add("video-badge");

        Label name = new Label(file.getName());
        name.setStyle("-fx-font-weight: bold;");

        Button openExternal = new Button("Play in System Player");
        openExternal.getStyleClass().add("btn-outline-primary");
        openExternal.setOnAction(e -> {
            try {
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(file);
                }
            } catch (Exception ex) {
                if (onError != null) {
                    onError.accept("Could not open video externally: " + ex.getMessage());
                }
            }
        });

        HBox row = new HBox(12, badge, name, new Region(), openExternal);
        HBox.setHgrow(row.getChildren().get(2), Priority.ALWAYS);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("card-compact");
        mediaContainer.getChildren().setAll(row);
        mediaContainer.setVisible(true);
        mediaContainer.setManaged(true);
    }

    private double[] fitDimensions(double w, double h, double maxW, double maxH) {
        if (w <= 0 || h <= 0) {
            return new double[]{maxW, maxH};
        }
        double scale = Math.min(1.0, Math.min(maxW / w, maxH / h));
        return new double[]{Math.round(w * scale), Math.round(h * scale)};
    }

    private void openImageLightbox(File file, boolean isReel) {
        Image fullImg = new Image(file.toURI().toString());
        if (fullImg.isError()) {
            return;
        }

        ImageView view = new ImageView(fullImg);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        double[] dims = fitDimensions(fullImg.getWidth(), fullImg.getHeight(), 960, 680);
        view.setFitWidth(dims[0]);
        view.setFitHeight(dims[1]);

        Button closeBtn = new Button("Close");
        closeBtn.getStyleClass().add("btn-secondary");

        StackPane root = new StackPane(view, closeBtn);
        StackPane.setAlignment(closeBtn, Pos.TOP_RIGHT);
        StackPane.setMargin(closeBtn, new Insets(16));
        root.setStyle("-fx-background-color: #090D16; -fx-padding: 20;");

        Stage modal = new Stage();
        if (getScene() != null && getScene().getWindow() != null) {
            modal.initOwner(getScene().getWindow());
        }
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle("@" + post.getAuthorUsername() + (isReel ? " — Reel" : " — Photo"));

        closeBtn.setOnAction(e -> modal.close());
        root.setOnMouseClicked(e -> {
            if (e.getTarget() == root) {
                modal.close();
            }
        });

        Scene modalScene = new Scene(root, Math.max(480, dims[0] + 60), Math.max(380, dims[1] + 60));
        if (getScene() != null) {
            modalScene.getStylesheets().addAll(getScene().getStylesheets());
        }
        modal.setScene(modalScene);
        modal.show();
    }

    private void enterEditMode() {
        TextArea editArea = new TextArea(post.getContent());
        editArea.setWrapText(true);
        editArea.setPrefRowCount(3);

        AtomicReference<String> editedMediaPath = new AtomicReference<>(post.getImagePath());
        AtomicReference<Post.MediaType> editedMediaType = new AtomicReference<>(post.getMediaType());
        Label mediaStatus = new Label();
        mediaStatus.getStyleClass().addAll("text-muted", "text-small");

        Runnable syncMediaLabel = () -> {
            String path = editedMediaPath.get();
            if (path != null && !path.isBlank()) {
                mediaStatus.setText("Attached: " + new File(path).getName());
            } else {
                mediaStatus.setText("No media attached");
            }
        };
        syncMediaLabel.run();

        Button changeMediaBtn = new Button("Media");
        changeMediaBtn.setGraphic(IconFactory.create(IconFactory.Icon.IMAGE, 14, "action-icon"));
        changeMediaBtn.getStyleClass().add("btn-media-attach");
        changeMediaBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Select Photo, Reel, or Video");
            chooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("Media Files", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp", "*.mp4", "*.m4v")
            );
            File file = chooser.showOpenDialog(getScene() != null ? getScene().getWindow() : null);
            if (file != null) {
                editedMediaPath.set(file.getAbsolutePath());
                String lower = file.getName().toLowerCase();
                if (lower.endsWith(".mp4") || lower.endsWith(".m4v")) {
                    editedMediaType.set(Post.MediaType.VIDEO);
                } else if (lower.endsWith(".gif")) {
                    editedMediaType.set(Post.MediaType.REEL);
                } else {
                    editedMediaType.set(Post.MediaType.IMAGE);
                }
                syncMediaLabel.run();
            }
        });

        Button removeMediaBtn = new Button("Remove Media");
        removeMediaBtn.getStyleClass().add("btn-danger-ghost");
        removeMediaBtn.setOnAction(e -> {
            editedMediaPath.set(null);
            editedMediaType.set(Post.MediaType.NONE);
            syncMediaLabel.run();
        });

        HBox mediaRow = new HBox(8, changeMediaBtn, removeMediaBtn, mediaStatus);
        mediaRow.setAlignment(Pos.CENTER_LEFT);

        Label counter = new Label(editArea.getText().length() + " / " + ValidationUtil.MAX_POST_LENGTH);
        counter.getStyleClass().add("counter-normal");
        editArea.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal.length() > ValidationUtil.MAX_POST_LENGTH) {
                editArea.setText(newVal.substring(0, ValidationUtil.MAX_POST_LENGTH));
                return;
            }
            counter.setText(newVal.length() + " / " + ValidationUtil.MAX_POST_LENGTH);
        });

        Button saveBtn = new Button("Save");
        saveBtn.getStyleClass().add("btn-primary");
        Button cancelBtn = new Button("Cancel");
        cancelBtn.getStyleClass().add("btn-secondary");

        cancelBtn.setOnAction(e -> bodyContainer.getChildren().setAll(contentLabel, mediaContainer));
        saveBtn.setOnAction(e -> {
            saveBtn.setDisable(true);
            String updatedText = editArea.getText();
            String updatedMedia = editedMediaPath.get();
            Post.MediaType updatedType = editedMediaType.get();
            AsyncExecutor.runAsync(
                    () -> services.getPostService().editPost(post.getId(), currentUserId, updatedText, updatedMedia, updatedType),
                    updatedPost -> {
                        this.post = updatedPost;
                        bodyContainer.getChildren().setAll(contentLabel, mediaContainer);
                        bindPost();
                        if (onPostMutated != null) {
                            onPostMutated.run();
                        }
                    },
                    err -> {
                        saveBtn.setDisable(false);
                        if (onError != null) {
                            onError.accept(err.getMessage());
                        }
                    }
            );
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox controls = new HBox(8, counter, spacer, cancelBtn, saveBtn);
        controls.setAlignment(Pos.CENTER_LEFT);

        bodyContainer.getChildren().setAll(editArea, mediaRow, controls);
    }

    private void confirmAndDeletePost() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Delete Post");
        confirm.setHeaderText("Delete this post permanently?");
        confirm.setContentText("This action removes the post along with its likes and comments.");
        confirm.showAndWait().ifPresent(result -> {
            if (result == ButtonType.OK) {
                disposeMediaPlayer();
                AsyncExecutor.runAsync(
                        () -> services.getPostService().deletePost(post.getId(), currentUserId),
                        () -> {
                            if (onPostMutated != null) {
                                onPostMutated.run();
                            }
                        },
                        err -> {
                            if (onError != null) {
                                onError.accept(err.getMessage());
                            }
                        }
                );
            }
        });
    }

    private void handleToggleLike() {
        likeButton.setDisable(true);
        AsyncExecutor.runAsync(
                () -> services.getPostService().toggleLike(post.getId(), currentUserId),
                updated -> {
                    this.post = updated;
                    bindPost();
                    likeButton.setDisable(false);
                    if (onPostMutated != null) {
                        onPostMutated.run();
                    }
                },
                err -> {
                    likeButton.setDisable(false);
                    if (onError != null) {
                        onError.accept(err.getMessage());
                    }
                }
        );
    }

    private void toggleComments() {
        commentsExpanded = !commentsExpanded;
        commentsContainer.setVisible(commentsExpanded);
        commentsContainer.setManaged(commentsExpanded);
        if (commentsExpanded) {
            loadComments();
        }
    }

    private void loadComments() {
        AsyncExecutor.runAsync(
                () -> services.getPostService().getComments(post.getId()),
                this::renderComments,
                err -> {
                    if (onError != null) {
                        onError.accept(err.getMessage());
                    }
                }
        );
    }

    private void renderComments(List<Comment> comments) {
        commentsListBox.getChildren().clear();
        if (comments.isEmpty()) {
            Label empty = new Label("No replies yet. Be the first to comment.");
            empty.getStyleClass().addAll("text-muted", "text-small");
            commentsListBox.getChildren().add(empty);
            return;
        }
        for (Comment comment : comments) {
            commentsListBox.getChildren().add(buildCommentRow(comment));
        }
    }

    private VBox buildCommentRow(Comment comment) {
        AvatarView avatar = new AvatarView(28);
        avatar.configure(comment.getAuthorFullName(), comment.getAuthorUsername(),
                comment.getAuthorAvatarPath(), comment.getAuthorAvatarColor());

        Label author = new Label(comment.getAuthorFullName());
        author.getStyleClass().add("author-name");
        author.setStyle("-fx-font-size: 13px;");
        author.setOnMouseClicked(e -> onOpenProfile.accept(comment.getUserId()));

        Label handle = new Label("@" + comment.getAuthorUsername() + " · "
                + TimeFormatter.formatRelative(comment.getCreatedAt()));
        handle.getStyleClass().addAll("text-muted", "text-small");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox top = new HBox(8, avatar, author, handle, spacer);
        top.setAlignment(Pos.CENTER_LEFT);

        if (comment.getUserId() == currentUserId) {
            Button delBtn = new Button();
            delBtn.setGraphic(IconFactory.createColored(IconFactory.Icon.TRASH, 13, "#EF4444"));
            delBtn.getStyleClass().add("btn-danger-ghost");
            delBtn.setTooltip(new Tooltip("Delete comment"));
            delBtn.setOnAction(e -> handleDeleteComment(comment.getId()));
            top.getChildren().add(delBtn);
        }

        Label text = new Label(comment.getContent());
        text.setWrapText(true);
        text.setPadding(new Insets(2, 0, 0, 36));

        VBox box = new VBox(4, top, text);
        box.getStyleClass().add("comment-item");
        return box;
    }

    private void handleAddComment() {
        String text = commentInput.getText();
        if (text == null || text.trim().isEmpty()) {
            return;
        }
        sendCommentButton.setDisable(true);
        AsyncExecutor.runAsync(
                () -> services.getPostService().addComment(post.getId(), currentUserId, text),
                saved -> {
                    commentInput.clear();
                    sendCommentButton.setDisable(false);
                    post.setCommentCount(post.getCommentCount() + 1);
                    bindPost();
                    loadComments();
                    if (onPostMutated != null) {
                        onPostMutated.run();
                    }
                },
                err -> {
                    sendCommentButton.setDisable(false);
                    if (onError != null) {
                        onError.accept(err.getMessage());
                    }
                }
        );
    }

    private void handleDeleteComment(long commentId) {
        AsyncExecutor.runAsync(
                () -> services.getPostService().deleteComment(commentId, currentUserId),
                () -> {
                    post.setCommentCount(Math.max(0, post.getCommentCount() - 1));
                    bindPost();
                    loadComments();
                    if (onPostMutated != null) {
                        onPostMutated.run();
                    }
                },
                err -> {
                    if (onError != null) {
                        onError.accept(err.getMessage());
                    }
                }
        );
    }
}
