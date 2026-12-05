package com.chatterstream.controller;

import com.chatterstream.controller.component.NotificationCard;
import com.chatterstream.model.Notification;
import com.chatterstream.util.AsyncExecutor;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * Controller for the Notifications screen.
 */
public class NotificationsController {
    @FXML
    private Button markAllReadButton;
    @FXML
    private VBox notificationsContainer;
    @FXML
    private Label errorLabel;

    private NavigationManager navigation;

    public void init(NavigationManager navigation) {
        this.navigation = navigation;
        loadNotifications();
    }

    @FXML
    private void handleMarkAllRead() {
        long userId = navigation.getServices().getSessionManager().getCurrentUserId();
        markAllReadButton.setDisable(true);
        AsyncExecutor.runAsync(
                () -> navigation.getServices().getNotificationService().markAllAsRead(userId),
                () -> {
                    markAllReadButton.setDisable(false);
                    loadNotifications();
                    navigation.refreshUnreadBadge();
                },
                err -> {
                    markAllReadButton.setDisable(false);
                    showError(err.getMessage());
                }
        );
    }

    @FXML
    private void handleRefresh() {
        loadNotifications();
        navigation.refreshUnreadBadge();
    }

    private void loadNotifications() {
        hideError();
        long userId = navigation.getServices().getSessionManager().getCurrentUserId();
        AsyncExecutor.runAsync(
                () -> navigation.getServices().getNotificationService().getNotifications(userId, 50),
                this::renderNotifications,
                err -> showError(err.getMessage())
        );
    }

    private void renderNotifications(List<Notification> notifications) {
        notificationsContainer.getChildren().clear();
        if (notifications.isEmpty()) {
            VBox emptyCard = new VBox(6);
            emptyCard.getStyleClass().add("card");
            Label title = new Label("You're all caught up");
            title.getStyleClass().add("section-title");
            Label desc = new Label("When people follow you, like your posts, or leave comments, they will appear here.");
            desc.getStyleClass().add("text-muted");
            desc.setWrapText(true);
            emptyCard.getChildren().addAll(title, desc);
            notificationsContainer.getChildren().add(emptyCard);
            return;
        }

        long userId = navigation.getServices().getSessionManager().getCurrentUserId();
        for (Notification notification : notifications) {
            NotificationCard card = new NotificationCard(
                    notification,
                    navigation::openProfile,
                    notificationId -> markSingleRead(notificationId, userId)
            );
            notificationsContainer.getChildren().add(card);
        }
    }

    private void markSingleRead(long notificationId, long userId) {
        AsyncExecutor.runAsync(
                () -> navigation.getServices().getNotificationService().markAsRead(notificationId, userId),
                () -> {
                    loadNotifications();
                    navigation.refreshUnreadBadge();
                },
                err -> showError(err.getMessage())
        );
    }

    private void showError(String message) {
        errorLabel.setText(message != null ? message : "Unable to load notifications.");
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
