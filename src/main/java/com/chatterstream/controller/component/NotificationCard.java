package com.chatterstream.controller.component;

import com.chatterstream.model.Notification;
import com.chatterstream.util.TimeFormatter;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/**
 * Reusable notification card displaying vector activity icon, actor avatar, and read state.
 */
public class NotificationCard extends HBox {
    public NotificationCard(Notification notification,
                            Consumer<Long> onOpenActorProfile,
                            Consumer<Long> onMarkRead) {
        getStyleClass().add("card");
        if (!notification.isRead()) {
            getStyleClass().add("notification-unread");
        }
        setSpacing(12);
        setAlignment(Pos.CENTER_LEFT);

        IconFactory.Icon icon = switch (notification.getType()) {
            case FOLLOW -> IconFactory.Icon.USER;
            case LIKE -> IconFactory.Icon.HEART_FILLED;
            case COMMENT -> IconFactory.Icon.COMMENT;
        };
        String iconColor = switch (notification.getType()) {
            case FOLLOW -> "#4F46E5";
            case LIKE -> "#F91880";
            case COMMENT -> "#0EA5E9";
        };
        String typeLabel = switch (notification.getType()) {
            case FOLLOW -> "New Follower";
            case LIKE -> "Like";
            case COMMENT -> "Reply";
        };

        StackPane typeBadge = new StackPane(IconFactory.createColored(icon, 16, iconColor));
        typeBadge.setPrefSize(34, 34);
        typeBadge.setMinSize(34, 34);
        typeBadge.setStyle("-fx-background-color: rgba(79, 70, 229, 0.08); -fx-background-radius: 999;");

        AvatarView avatar = new AvatarView(40);
        avatar.configure(notification.getActorFullName(), notification.getActorUsername(),
                notification.getActorAvatarPath(), notification.getActorAvatarColor());
        avatar.setStyle(avatar.getStyle() + " -fx-cursor: hand;");
        avatar.setOnMouseClicked(e -> onOpenActorProfile.accept(notification.getActorId()));

        Label messageLabel = new Label(notification.getMessage());
        messageLabel.setWrapText(true);
        messageLabel.setStyle((notification.isRead() ? "" : "-fx-font-weight: bold;") + " -fx-cursor: hand;");
        messageLabel.setOnMouseClicked(e -> onOpenActorProfile.accept(notification.getActorId()));

        Label metaLabel = new Label(typeLabel + " · " + TimeFormatter.formatRelative(notification.getCreatedAt()));
        metaLabel.getStyleClass().addAll("text-muted", "text-small");

        VBox content = new VBox(3, messageLabel, metaLabel);
        HBox.setHgrow(content, Priority.ALWAYS);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.SOMETIMES);

        getChildren().addAll(typeBadge, avatar, content, spacer);

        if (!notification.isRead()) {
            Region dot = new Region();
            dot.setPrefSize(8, 8);
            dot.setMinSize(8, 8);
            dot.setMaxSize(8, 8);
            dot.getStyleClass().add("unread-dot");

            Button markBtn = new Button("Mark read");
            markBtn.getStyleClass().add("btn-secondary");
            markBtn.setOnAction(e -> onMarkRead.accept(notification.getId()));
            getChildren().addAll(dot, markBtn);
        } else {
            Label readLabel = new Label("Read");
            readLabel.getStyleClass().addAll("text-muted", "text-small");
            getChildren().add(readLabel);
        }
    }
}
