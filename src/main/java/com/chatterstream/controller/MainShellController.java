package com.chatterstream.controller;

import com.chatterstream.controller.component.AvatarView;
import com.chatterstream.controller.component.IconFactory;
import com.chatterstream.controller.component.UserCard;
import com.chatterstream.model.CommunityStats;
import com.chatterstream.model.TrendingTopic;
import com.chatterstream.model.User;
import com.chatterstream.util.AsyncExecutor;
import javafx.animation.FadeTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.io.IOException;
import java.util.List;

/**
 * Controller for the three-column dashboard shell (left nav, center router, right widgets).
 */
public class MainShellController {
    @FXML
    private Button navHomeButton;
    @FXML
    private Button navExploreButton;
    @FXML
    private Button navNotificationsButton;
    @FXML
    private Button navProfileButton;
    @FXML
    private Button navSettingsButton;
    @FXML
    private Button newPostCtaButton;
    @FXML
    private Button logoutButton;
    @FXML
    private StackPane notifIconSlot;
    @FXML
    private StackPane suggestedIconSlot;
    @FXML
    private StackPane trendingIconSlot;
    @FXML
    private StackPane statsIconSlot;
    @FXML
    private Label unreadBadgeLabel;
    @FXML
    private StackPane sidebarAvatarContainer;
    @FXML
    private Label sidebarFullNameLabel;
    @FXML
    private Label sidebarUsernameLabel;
    @FXML
    private StackPane centerContentPane;

    @FXML
    private VBox suggestedUsersBox;
    @FXML
    private VBox trendingTopicsBox;
    @FXML
    private Label statUsersLabel;
    @FXML
    private Label statPostsLabel;
    @FXML
    private Label statLikesLabel;
    @FXML
    private Label statCommentsLabel;

    private NavigationManager navigation;
    private final AvatarView sidebarAvatar = new AvatarView(36);

    public void init(NavigationManager navigation) {
        this.navigation = navigation;
        sidebarAvatarContainer.getChildren().setAll(sidebarAvatar);
        installVectorIcons();
        refreshSidebarData();
    }

    private void installVectorIcons() {
        navHomeButton.setGraphic(IconFactory.create(IconFactory.Icon.HOME, 18, "nav-icon"));
        navExploreButton.setGraphic(IconFactory.create(IconFactory.Icon.EXPLORE, 18, "nav-icon"));
        notifIconSlot.getChildren().setAll(IconFactory.create(IconFactory.Icon.BELL, 18, "nav-icon"));
        navProfileButton.setGraphic(IconFactory.create(IconFactory.Icon.USER, 18, "nav-icon"));
        navSettingsButton.setGraphic(IconFactory.create(IconFactory.Icon.SETTINGS, 18, "nav-icon"));
        logoutButton.setGraphic(IconFactory.create(IconFactory.Icon.LOGOUT, 18, "nav-icon"));
        if (newPostCtaButton != null) {
            newPostCtaButton.setGraphic(IconFactory.createColored(IconFactory.Icon.PLUS, 16, "#FFFFFF"));
        }
        if (suggestedIconSlot != null) {
            suggestedIconSlot.getChildren().setAll(IconFactory.createColored(IconFactory.Icon.SPARKLE, 16, "#4F46E5"));
        }
        if (trendingIconSlot != null) {
            trendingIconSlot.getChildren().setAll(IconFactory.createColored(IconFactory.Icon.TREND, 16, "#0EA5E9"));
        }
        if (statsIconSlot != null) {
            statsIconSlot.getChildren().setAll(IconFactory.createColored(IconFactory.Icon.CHECK, 16, "#10B981"));
        }
    }

    public void showScreen(Screen screen, Long targetUserId, String searchQuery) {
        updateActiveNav(screen);
        try {
            switch (screen) {
                case HOME -> {
                    FXMLLoader loader = navigation.createLoader("/fxml/home-feed.fxml");
                    Parent view = loader.load();
                    HomeFeedController controller = loader.getController();
                    controller.init(navigation);
                    setCenterView(view);
                }
                case EXPLORE -> {
                    FXMLLoader loader = navigation.createLoader("/fxml/explore.fxml");
                    Parent view = loader.load();
                    ExploreController controller = loader.getController();
                    controller.init(navigation, searchQuery);
                    setCenterView(view);
                }
                case PROFILE -> {
                    long userId = targetUserId != null
                            ? targetUserId
                            : navigation.getServices().getSessionManager().getCurrentUserId();
                    FXMLLoader loader = navigation.createLoader("/fxml/profile.fxml");
                    Parent view = loader.load();
                    ProfileController controller = loader.getController();
                    controller.init(navigation, userId);
                    setCenterView(view);
                }
                case EDIT_PROFILE -> {
                    FXMLLoader loader = navigation.createLoader("/fxml/edit-profile.fxml");
                    Parent view = loader.load();
                    EditProfileController controller = loader.getController();
                    controller.init(navigation);
                    setCenterView(view);
                }
                case FOLLOWERS -> {
                    long userId = targetUserId != null
                            ? targetUserId
                            : navigation.getServices().getSessionManager().getCurrentUserId();
                    FXMLLoader loader = navigation.createLoader("/fxml/follow-list.fxml");
                    Parent view = loader.load();
                    FollowListController controller = loader.getController();
                    controller.init(navigation, userId, FollowListController.Mode.FOLLOWERS);
                    setCenterView(view);
                }
                case FOLLOWING -> {
                    long userId = targetUserId != null
                            ? targetUserId
                            : navigation.getServices().getSessionManager().getCurrentUserId();
                    FXMLLoader loader = navigation.createLoader("/fxml/follow-list.fxml");
                    Parent view = loader.load();
                    FollowListController controller = loader.getController();
                    controller.init(navigation, userId, FollowListController.Mode.FOLLOWING);
                    setCenterView(view);
                }
                case NOTIFICATIONS -> {
                    FXMLLoader loader = navigation.createLoader("/fxml/notifications.fxml");
                    Parent view = loader.load();
                    NotificationsController controller = loader.getController();
                    controller.init(navigation);
                    setCenterView(view);
                }
                case SETTINGS -> {
                    FXMLLoader loader = navigation.createLoader("/fxml/settings.fxml");
                    Parent view = loader.load();
                    SettingsController controller = loader.getController();
                    controller.init(navigation);
                    setCenterView(view);
                }
                default -> {
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load screen: " + screen, e);
        }

        refreshSidebarData();
    }

    public void refreshSidebarData() {
        User current = navigation.getServices().getSessionManager().getCurrentUser();
        if (current == null) {
            return;
        }
        sidebarAvatar.configure(current.getFullName(), current.getUsername(),
                current.getAvatarPath(), current.getAvatarColor());
        sidebarFullNameLabel.setText(current.getFullName());
        sidebarUsernameLabel.setText("@" + current.getUsername());

        long currentUserId = current.getId();
        refreshUnreadBadge();

        AsyncExecutor.runAsync(
                () -> {
                    List<User> suggested = navigation.getServices().getUserService()
                            .getSuggestedUsers(currentUserId, 4);
                    List<TrendingTopic> topics = navigation.getServices().getPostService()
                            .getTrendingTopics(5);
                    CommunityStats stats = navigation.getServices().getPostService()
                            .getCommunityStats();
                    return new SidebarSnapshot(suggested, topics, stats);
                },
                snapshot -> {
                    renderSuggestedUsers(snapshot.suggested(), currentUserId);
                    renderTrendingTopics(snapshot.topics());
                    renderCommunityStats(snapshot.stats());
                },
                err -> {
                    // Non-fatal sidebar background error
                }
        );
    }

    public void refreshUnreadBadge() {
        User current = navigation.getServices().getSessionManager().getCurrentUser();
        if (current == null) {
            return;
        }
        long userId = current.getId();
        AsyncExecutor.runAsync(
                () -> navigation.getServices().getNotificationService().getUnreadCount(userId),
                count -> {
                    unreadBadgeLabel.setText(String.valueOf(count));
                    boolean visible = count > 0;
                    unreadBadgeLabel.setVisible(visible);
                    unreadBadgeLabel.setManaged(visible);
                },
                err -> {
                }
        );
    }

    private void renderSuggestedUsers(List<User> users, long currentUserId) {
        suggestedUsersBox.getChildren().clear();
        if (users.isEmpty()) {
            Label empty = new Label("No new suggestions right now.");
            empty.getStyleClass().addAll("text-muted", "text-small");
            empty.setWrapText(true);
            suggestedUsersBox.getChildren().add(empty);
            return;
        }
        for (User user : users) {
            UserCard card = new UserCard(
                    user,
                    navigation.getServices(),
                    currentUserId,
                    true,
                    navigation::openProfile,
                    this::refreshSidebarData,
                    err -> {}
            );
            suggestedUsersBox.getChildren().add(card);
        }
    }

    private void renderTrendingTopics(List<TrendingTopic> topics) {
        trendingTopicsBox.getChildren().clear();
        if (topics.isEmpty()) {
            Label empty = new Label("No #hashtags yet. Add #tags to your posts!");
            empty.getStyleClass().addAll("text-muted", "text-small");
            empty.setWrapText(true);
            trendingTopicsBox.getChildren().add(empty);
            return;
        }
        for (TrendingTopic topic : topics) {
            Label tagLabel = new Label(topic.tag());
            tagLabel.setStyle("-fx-font-weight: bold;");

            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);

            String postWord = topic.postCount() == 1 ? "post" : "posts";
            Label countLabel = new Label(topic.postCount() + " " + postWord);
            countLabel.getStyleClass().addAll("text-muted", "text-small");

            HBox chip = new HBox(8, tagLabel, spacer, countLabel);
            chip.setAlignment(Pos.CENTER_LEFT);
            chip.getStyleClass().add("trending-chip");
            chip.setOnMouseClicked(e -> navigation.openExploreWithQuery(topic.tag()));
            trendingTopicsBox.getChildren().add(chip);
        }
    }

    private void renderCommunityStats(CommunityStats stats) {
        statUsersLabel.setText(String.valueOf(stats.totalUsers()));
        statPostsLabel.setText(String.valueOf(stats.totalPosts()));
        statLikesLabel.setText(String.valueOf(stats.totalLikes()));
        statCommentsLabel.setText(String.valueOf(stats.totalComments()));
    }

    private void setCenterView(Node view) {
        centerContentPane.getChildren().setAll(view);
        FadeTransition fade = new FadeTransition(Duration.millis(140), view);
        fade.setFromValue(0.85);
        fade.setToValue(1.0);
        fade.play();
    }

    private void updateActiveNav(Screen active) {
        List<Button> buttons = List.of(
                navHomeButton, navExploreButton, navNotificationsButton, navProfileButton, navSettingsButton
        );
        for (Button btn : buttons) {
            btn.getStyleClass().remove("nav-button-active");
        }
        Button activeButton = switch (active) {
            case HOME -> navHomeButton;
            case EXPLORE -> navExploreButton;
            case NOTIFICATIONS -> navNotificationsButton;
            case PROFILE, EDIT_PROFILE, FOLLOWERS, FOLLOWING -> navProfileButton;
            case SETTINGS -> navSettingsButton;
            default -> null;
        };
        if (activeButton != null && !activeButton.getStyleClass().contains("nav-button-active")) {
            activeButton.getStyleClass().add("nav-button-active");
        }
    }

    @FXML
    private void handleNavHome() {
        navigation.navigateTo(Screen.HOME);
    }

    @FXML
    private void handleNavExplore() {
        navigation.navigateTo(Screen.EXPLORE);
    }

    @FXML
    private void handleNavNotifications() {
        navigation.navigateTo(Screen.NOTIFICATIONS);
    }

    @FXML
    private void handleNavProfile() {
        navigation.openProfile(navigation.getServices().getSessionManager().getCurrentUserId());
    }

    @FXML
    private void handleNavSettings() {
        navigation.navigateTo(Screen.SETTINGS);
    }

    @FXML
    private void handleLogout() {
        navigation.getServices().getAuthService().logout();
        navigation.showLogin();
    }

    private record SidebarSnapshot(List<User> suggested, List<TrendingTopic> topics, CommunityStats stats) {
    }
}
