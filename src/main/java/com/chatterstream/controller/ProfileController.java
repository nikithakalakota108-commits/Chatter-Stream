package com.chatterstream.controller;

import com.chatterstream.controller.component.PostCard;
import com.chatterstream.controller.component.ProfileHeader;
import com.chatterstream.model.Post;
import com.chatterstream.model.User;
import com.chatterstream.util.AsyncExecutor;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Controller for the User Profile screen.
 */
public class ProfileController {
    @FXML
    private Label headerTitleLabel;
    @FXML
    private Label headerSubtitleLabel;
    @FXML
    private VBox profileHeaderContainer;
    @FXML
    private VBox postsContainer;
    @FXML
    private Label errorLabel;

    private NavigationManager navigation;
    private long targetUserId;

    public void init(NavigationManager navigation, long targetUserId) {
        this.navigation = navigation;
        this.targetUserId = targetUserId;
        loadProfile();
    }

    @FXML
    private void handleRefresh() {
        loadProfile();
        navigation.refreshSidebar();
    }

    private void loadProfile() {
        hideError();
        long currentUserId = navigation.getServices().getSessionManager().getCurrentUserId();
        AsyncExecutor.runAsync(
                () -> {
                    User profileUser = navigation.getServices().getUserService()
                            .getProfile(targetUserId, currentUserId);
                    List<Post> posts = navigation.getServices().getPostService()
                            .getUserPosts(targetUserId, currentUserId, 50, 0);
                    return new ProfileSnapshot(profileUser, posts);
                },
                snapshot -> {
                    User user = snapshot.user();
                    headerTitleLabel.setText(user.getFullName());
                    headerSubtitleLabel.setText("@" + user.getUsername() + " • " + user.getPostsCount() + " posts");

                    ProfileHeader header = new ProfileHeader(
                            user,
                            currentUserId,
                            navigation::openEditProfile,
                            this::handleToggleFollow,
                            () -> navigation.openFollowers(user.getId()),
                            () -> navigation.openFollowing(user.getId())
                    );
                    profileHeaderContainer.getChildren().setAll(header);
                    renderPosts(snapshot.posts(), currentUserId);
                },
                err -> showError(err.getMessage())
        );
    }

    private void handleToggleFollow() {
        long currentUserId = navigation.getServices().getSessionManager().getCurrentUserId();
        AsyncExecutor.runAsync(
                () -> navigation.getServices().getUserService().toggleFollow(currentUserId, targetUserId),
                nowFollowing -> {
                    loadProfile();
                    navigation.refreshSidebar();
                },
                err -> showError(err.getMessage())
        );
    }

    private void renderPosts(List<Post> posts, long currentUserId) {
        postsContainer.getChildren().clear();
        if (posts.isEmpty()) {
            Label empty = new Label("No posts published yet.");
            empty.getStyleClass().add("text-muted");
            postsContainer.getChildren().add(empty);
            return;
        }
        for (Post post : posts) {
            PostCard card = new PostCard(
                    post,
                    navigation.getServices(),
                    currentUserId,
                    navigation::openProfile,
                    () -> {
                        loadProfile();
                        navigation.refreshSidebar();
                    },
                    this::showError
            );
            postsContainer.getChildren().add(card);
        }
    }

    private void showError(String message) {
        errorLabel.setText(message != null ? message : "Unable to load profile.");
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    private record ProfileSnapshot(User user, List<Post> posts) {
    }
}
