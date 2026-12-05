package com.chatterstream.controller.component;

import com.chatterstream.model.User;
import com.chatterstream.util.TimeFormatter;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Reusable profile header displaying cover banner, avatar, bio, and follower/following pills.
 */
public class ProfileHeader extends VBox {
    public ProfileHeader(User profileUser,
                         long currentUserId,
                         Runnable onEditProfile,
                         Runnable onToggleFollow,
                         Runnable onOpenFollowers,
                         Runnable onOpenFollowing) {
        getStyleClass().add("card");
        setPadding(Insets.EMPTY);
        setSpacing(0);

        Region banner = new Region();
        banner.getStyleClass().add("profile-banner");
        banner.setPrefHeight(124);
        banner.setMinHeight(124);

        AvatarView avatar = new AvatarView(86);
        avatar.configure(profileUser.getFullName(), profileUser.getUsername(),
                profileUser.getAvatarPath(), profileUser.getAvatarColor());
        avatar.setStyle(avatar.getStyle() + " -fx-border-color: #FFFFFF; -fx-border-width: 4; -fx-border-radius: 999;");

        Button actionButton = new Button();
        if (profileUser.getId() == currentUserId) {
            actionButton.setText("Edit Profile");
            actionButton.setGraphic(IconFactory.create(IconFactory.Icon.EDIT, 14, "action-icon"));
            actionButton.getStyleClass().add("btn-secondary");
            actionButton.setOnAction(e -> onEditProfile.run());
        } else {
            if (profileUser.isFollowedByCurrentUser()) {
                actionButton.setText("Following");
                actionButton.getStyleClass().add("btn-following");
            } else {
                actionButton.setText("Follow");
                actionButton.getStyleClass().add("btn-outline-primary");
            }
            actionButton.setOnAction(e -> onToggleFollow.run());
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox avatarRow = new HBox(12, avatar, spacer, actionButton);
        avatarRow.setAlignment(Pos.BOTTOM_LEFT);
        VBox.setMargin(avatarRow, new Insets(-43, 22, 0, 22));

        Label fullNameLabel = new Label(profileUser.getFullName());
        fullNameLabel.getStyleClass().add("page-title");

        Label usernameLabel = new Label("@" + profileUser.getUsername());
        usernameLabel.getStyleClass().add("text-muted");

        VBox nameBlock = new VBox(2, fullNameLabel, usernameLabel);

        String bioText = (profileUser.getBio() == null || profileUser.getBio().isBlank())
                ? "No bio added yet."
                : profileUser.getBio();
        Label bioLabel = new Label(bioText);
        bioLabel.setWrapText(true);
        bioLabel.getStyleClass().add(
                (profileUser.getBio() == null || profileUser.getBio().isBlank()) ? "text-muted" : "post-body");

        HBox joinedRow = new HBox(6,
                IconFactory.create(IconFactory.Icon.CALENDAR, 14, "action-icon"),
                new Label("Joined " + TimeFormatter.formatFull(profileUser.getCreatedAt())));
        joinedRow.setAlignment(Pos.CENTER_LEFT);
        ((Label) joinedRow.getChildren().get(1)).getStyleClass().addAll("text-muted", "text-small");

        Button followersBtn = new Button(profileUser.getFollowersCount() + " Followers");
        followersBtn.getStyleClass().add("profile-stat-btn");
        followersBtn.setStyle("-fx-font-weight: bold;");
        followersBtn.setOnAction(e -> onOpenFollowers.run());

        Button followingBtn = new Button(profileUser.getFollowingCount() + " Following");
        followingBtn.getStyleClass().add("profile-stat-btn");
        followingBtn.setStyle("-fx-font-weight: bold;");
        followingBtn.setOnAction(e -> onOpenFollowing.run());

        Label postsCountLabel = new Label(profileUser.getPostsCount() + " Posts");
        postsCountLabel.getStyleClass().add("text-muted");
        postsCountLabel.setPadding(new Insets(5, 10, 5, 10));

        HBox statsRow = new HBox(8, followersBtn, followingBtn, postsCountLabel);
        statsRow.setAlignment(Pos.CENTER_LEFT);

        VBox details = new VBox(10, nameBlock, bioLabel, joinedRow, statsRow);
        details.setPadding(new Insets(12, 22, 20, 22));

        getChildren().addAll(banner, avatarRow, details);
    }
}
