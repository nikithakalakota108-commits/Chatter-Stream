package com.chatterstream.controller;

import com.chatterstream.controller.component.IconFactory;
import com.chatterstream.controller.component.PostCard;
import com.chatterstream.controller.component.UserCard;
import com.chatterstream.model.Post;
import com.chatterstream.model.User;
import com.chatterstream.util.AsyncExecutor;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Controller for the Explore screen (recent posts, photos, reels/videos, popular accounts, and search).
 */
public class ExploreController {
    private enum MediaFilter {
        ALL,
        REELS_AND_VIDEOS,
        PHOTOS
    }

    @FXML
    private TextField searchField;
    @FXML
    private StackPane searchIconSlot;
    @FXML
    private Button refreshButton;
    @FXML
    private Button filterAllButton;
    @FXML
    private Button filterReelsButton;
    @FXML
    private Button filterPhotosButton;
    @FXML
    private VBox accountsSection;
    @FXML
    private Label accountsHeadingLabel;
    @FXML
    private VBox popularUsersContainer;
    @FXML
    private Label postsHeadingLabel;
    @FXML
    private VBox postsContainer;
    @FXML
    private Label errorLabel;

    private NavigationManager navigation;
    private MediaFilter activeFilter = MediaFilter.ALL;

    public void init(NavigationManager navigation, String initialQuery) {
        this.navigation = navigation;
        if (searchIconSlot != null) {
            searchIconSlot.getChildren().setAll(IconFactory.create(IconFactory.Icon.SEARCH, 16, "action-icon"));
        }
        if (refreshButton != null) {
            refreshButton.setGraphic(IconFactory.create(IconFactory.Icon.REFRESH, 14, "action-icon"));
        }
        if (initialQuery != null && !initialQuery.isBlank()) {
            searchField.setText(initialQuery);
        }
        updateFilterButtons();
        loadExploreData();
    }

    @FXML
    private void handleFilterAll() {
        activeFilter = MediaFilter.ALL;
        updateFilterButtons();
        loadExploreData();
    }

    @FXML
    private void handleFilterReels() {
        activeFilter = MediaFilter.REELS_AND_VIDEOS;
        updateFilterButtons();
        loadExploreData();
    }

    @FXML
    private void handleFilterPhotos() {
        activeFilter = MediaFilter.PHOTOS;
        updateFilterButtons();
        loadExploreData();
    }

    @FXML
    private void handleSearch() {
        loadExploreData();
    }

    @FXML
    private void handleClearSearch() {
        searchField.clear();
        activeFilter = MediaFilter.ALL;
        updateFilterButtons();
        loadExploreData();
    }

    @FXML
    private void handleRefresh() {
        loadExploreData();
        navigation.refreshSidebar();
    }

    private void updateFilterButtons() {
        List<Button> pills = List.of(filterAllButton, filterReelsButton, filterPhotosButton);
        for (Button btn : pills) {
            btn.getStyleClass().remove("filter-pill-active");
        }
        Button active = switch (activeFilter) {
            case ALL -> filterAllButton;
            case REELS_AND_VIDEOS -> filterReelsButton;
            case PHOTOS -> filterPhotosButton;
        };
        if (!active.getStyleClass().contains("filter-pill-active")) {
            active.getStyleClass().add("filter-pill-active");
        }
    }

    private void loadExploreData() {
        hideError();
        long currentUserId = navigation.getServices().getSessionManager().getCurrentUserId();
        String query = searchField.getText() != null ? searchField.getText().trim() : "";
        boolean searching = !query.isEmpty();

        boolean showAccounts = activeFilter == MediaFilter.ALL;
        accountsSection.setVisible(showAccounts);
        accountsSection.setManaged(showAccounts);
        accountsHeadingLabel.setText(searching ? "Matching Accounts" : "Popular Accounts");

        String heading = switch (activeFilter) {
            case REELS_AND_VIDEOS -> searching ? "Reels & Videos matching \"" + query + "\"" : "Reels & Videos";
            case PHOTOS -> searching ? "Photos matching \"" + query + "\"" : "Photos";
            case ALL -> searching ? "Posts matching \"" + query + "\"" : "Recent Posts";
        };
        postsHeadingLabel.setText(heading);

        AsyncExecutor.runAsync(
                () -> {
                    List<User> users = !showAccounts
                            ? List.of()
                            : (searching
                                    ? navigation.getServices().getUserService().searchUsers(query, currentUserId, 8)
                                    : navigation.getServices().getUserService().getPopularUsers(currentUserId, 5));
                    List<Post> posts = searching
                            ? navigation.getServices().getPostService().searchPosts(query, currentUserId, 60, 0)
                            : navigation.getServices().getPostService().getExplorePosts(currentUserId, 60, 0);

                    List<Post> filteredPosts = switch (activeFilter) {
                        case ALL -> posts;
                        case REELS_AND_VIDEOS -> posts.stream()
                                .filter(p -> p.getMediaType() == Post.MediaType.REEL
                                        || p.getMediaType() == Post.MediaType.VIDEO)
                                .toList();
                        case PHOTOS -> posts.stream()
                                .filter(p -> p.getMediaType() == Post.MediaType.IMAGE)
                                .toList();
                    };
                    return new ExploreSnapshot(users, filteredPosts);
                },
                snapshot -> {
                    if (showAccounts) {
                        renderUsers(snapshot.users(), currentUserId);
                    }
                    renderPosts(snapshot.posts(), currentUserId);
                },
                err -> showError(err.getMessage())
        );
    }

    private void renderUsers(List<User> users, long currentUserId) {
        popularUsersContainer.getChildren().clear();
        if (users.isEmpty()) {
            Label empty = new Label("No accounts found.");
            empty.getStyleClass().add("text-muted");
            popularUsersContainer.getChildren().add(empty);
            return;
        }
        for (User user : users) {
            UserCard card = new UserCard(
                    user,
                    navigation.getServices(),
                    currentUserId,
                    false,
                    navigation::openProfile,
                    navigation::refreshSidebar,
                    this::showError
            );
            popularUsersContainer.getChildren().add(card);
        }
    }

    private void renderPosts(List<Post> posts, long currentUserId) {
        postsContainer.getChildren().clear();
        if (posts.isEmpty()) {
            Label empty = new Label("No posts found for this view.");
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
                        loadExploreData();
                        navigation.refreshSidebar();
                    },
                    this::showError
            );
            postsContainer.getChildren().add(card);
        }
    }

    private void showError(String message) {
        errorLabel.setText(message != null ? message : "Unable to load explore feed.");
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    private record ExploreSnapshot(List<User> users, List<Post> posts) {
    }
}
