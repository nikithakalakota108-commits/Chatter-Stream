package com.chatterstream.controller.component;

import com.chatterstream.model.User;
import com.chatterstream.service.ServiceContext;
import com.chatterstream.util.AsyncExecutor;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/**
 * Reusable user card for Suggested Users, Explore, Followers, and Following screens.
 */
public class UserCard extends HBox {
    private final User user;
    private final ServiceContext services;
    private final long currentUserId;
    private final boolean compact;
    private final Consumer<Long> onOpenProfile;
    private final Runnable onFollowChanged;
    private final Consumer<String> onError;

    private final Button followButton = new Button();

    public UserCard(User user,
                    ServiceContext services,
                    long currentUserId,
                    boolean compact,
                    Consumer<Long> onOpenProfile,
                    Runnable onFollowChanged,
                    Consumer<String> onError) {
        this.user = user;
        this.services = services;
        this.currentUserId = currentUserId;
        this.compact = compact;
        this.onOpenProfile = onOpenProfile;
        this.onFollowChanged = onFollowChanged;
        this.onError = onError;

        getStyleClass().add(compact ? "card-compact" : "card");
        setSpacing(12);
        setAlignment(Pos.CENTER_LEFT);
        build();
    }

    private void build() {
        AvatarView avatar = new AvatarView(compact ? 38 : 46);
        avatar.configure(user.getFullName(), user.getUsername(), user.getAvatarPath(), user.getAvatarColor());
        avatar.setStyle(avatar.getStyle() + " -fx-cursor: hand;");
        avatar.setOnMouseClicked(e -> onOpenProfile.accept(user.getId()));

        Label fullName = new Label(user.getFullName());
        fullName.getStyleClass().add("author-name");
        fullName.setOnMouseClicked(e -> onOpenProfile.accept(user.getId()));

        Label handle = new Label("@" + user.getUsername() + " · " + user.getFollowersCount() + " followers");
        handle.getStyleClass().addAll("text-muted", "text-small");

        VBox info = new VBox(2, fullName, handle);
        if (!compact && user.getBio() != null && !user.getBio().isBlank()) {
            Label bio = new Label(user.getBio());
            bio.setWrapText(true);
            bio.getStyleClass().add("text-small");
            info.getChildren().add(bio);
        }
        HBox.setHgrow(info, Priority.ALWAYS);

        getChildren().addAll(avatar, info);

        if (user.getId() != currentUserId) {
            updateFollowButtonState();
            followButton.setOnAction(e -> handleToggleFollow());
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.SOMETIMES);
            getChildren().add(followButton);
        }
    }

    private void updateFollowButtonState() {
        followButton.getStyleClass().removeAll("btn-outline-primary", "btn-following");
        if (user.isFollowedByCurrentUser()) {
            followButton.setText("Following");
            followButton.getStyleClass().add("btn-following");
        } else {
            followButton.setText("Follow");
            followButton.getStyleClass().add("btn-outline-primary");
        }
    }

    private void handleToggleFollow() {
        followButton.setDisable(true);
        AsyncExecutor.runAsync(
                () -> services.getUserService().toggleFollow(currentUserId, user.getId()),
                nowFollowing -> {
                    user.setFollowedByCurrentUser(nowFollowing);
                    user.setFollowersCount(Math.max(0, user.getFollowersCount() + (nowFollowing ? 1 : -1)));
                    updateFollowButtonState();
                    followButton.setDisable(false);
                    if (onFollowChanged != null) {
                        onFollowChanged.run();
                    }
                },
                err -> {
                    followButton.setDisable(false);
                    if (onError != null) {
                        onError.accept(err.getMessage());
                    }
                }
        );
    }
}
