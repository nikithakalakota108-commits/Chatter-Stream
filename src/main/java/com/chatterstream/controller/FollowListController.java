package com.chatterstream.controller;

import com.chatterstream.controller.component.UserCard;
import com.chatterstream.model.User;
import com.chatterstream.util.AsyncExecutor;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Controller shared by the Followers and Following screens.
 */
public class FollowListController {
    public enum Mode {
        FOLLOWERS,
        FOLLOWING
    }

    @FXML
    private Label titleLabel;
    @FXML
    private Label subtitleLabel;
    @FXML
    private Button switchTabButton;
    @FXML
    private VBox usersContainer;
    @FXML
    private Label errorLabel;

    private NavigationManager navigation;
    private long targetUserId;
    private Mode mode;

    public void init(NavigationManager navigation, long targetUserId, Mode mode) {
        this.navigation = navigation;
        this.targetUserId = targetUserId;
        this.mode = mode;

        if (mode == Mode.FOLLOWERS) {
            titleLabel.setText("Followers");
            switchTabButton.setText("View Following");
        } else {
            titleLabel.setText("Following");
            switchTabButton.setText("View Followers");
        }
        loadList();
    }

    @FXML
    private void handleSwitchList() {
        if (mode == Mode.FOLLOWERS) {
            navigation.openFollowing(targetUserId);
        } else {
            navigation.openFollowers(targetUserId);
        }
    }

    @FXML
    private void handleBackToProfile() {
        navigation.openProfile(targetUserId);
    }

    private void loadList() {
        hideError();
        long currentUserId = navigation.getServices().getSessionManager().getCurrentUserId();
        AsyncExecutor.runAsync(
                () -> {
                    User profile = navigation.getServices().getUserService()
                            .getProfile(targetUserId, currentUserId);
                    List<User> list = (mode == Mode.FOLLOWERS)
                            ? navigation.getServices().getUserService().getFollowers(targetUserId, currentUserId)
                            : navigation.getServices().getUserService().getFollowing(targetUserId, currentUserId);
                    return new FollowSnapshot(profile, list);
                },
                snapshot -> {
                    String verb = mode == Mode.FOLLOWERS ? "People following @" : "Accounts followed by @";
                    subtitleLabel.setText(verb + snapshot.profile().getUsername());
                    renderUsers(snapshot.users(), currentUserId);
                },
                err -> showError(err.getMessage())
        );
    }

    private void renderUsers(List<User> users, long currentUserId) {
        usersContainer.getChildren().clear();
        if (users.isEmpty()) {
            String message = mode == Mode.FOLLOWERS
                    ? "No followers yet."
                    : "Not following anyone yet.";
            Label empty = new Label(message);
            empty.getStyleClass().add("text-muted");
            usersContainer.getChildren().add(empty);
            return;
        }
        for (User user : users) {
            UserCard card = new UserCard(
                    user,
                    navigation.getServices(),
                    currentUserId,
                    false,
                    navigation::openProfile,
                    () -> {
                        loadList();
                        navigation.refreshSidebar();
                    },
                    this::showError
            );
            usersContainer.getChildren().add(card);
        }
    }

    private void showError(String message) {
        errorLabel.setText(message != null ? message : "Unable to load users.");
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    private record FollowSnapshot(User profile, List<User> users) {
    }
}
