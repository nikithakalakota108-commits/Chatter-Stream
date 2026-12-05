package com.chatterstream.controller.component;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;

import java.io.File;

/**
 * Reusable circular avatar component supporting custom image files or colored initials.
 */
public class AvatarView extends StackPane {
    private final double size;

    public AvatarView(double size) {
        this.size = size;
        setPrefSize(size, size);
        setMinSize(size, size);
        setMaxSize(size, size);
        setAlignment(Pos.CENTER);
    }

    public void configure(String fullName, String username, String avatarPath, String avatarColor) {
        getChildren().clear();

        if (avatarPath != null && !avatarPath.isBlank()) {
            File file = new File(avatarPath);
            if (file.exists() && file.isFile()) {
                try {
                    Image img = new Image(file.toURI().toString(), size * 2, size * 2, true, true, false);
                    if (!img.isError()) {
                        ImageView imageView = new ImageView(img);
                        imageView.setFitWidth(size);
                        imageView.setFitHeight(size);
                        imageView.setPreserveRatio(false);
                        Circle clip = new Circle(size / 2.0, size / 2.0, size / 2.0);
                        imageView.setClip(clip);
                        getChildren().add(imageView);
                        setStyle("");
                        return;
                    }
                } catch (Exception ignored) {
                    // Fall back to initials badge if image fails to load
                }
            }
        }

        String color = (avatarColor != null && !avatarColor.isBlank()) ? avatarColor : "#4F46E5";
        setStyle("-fx-background-color: " + color + "; -fx-background-radius: 999;");

        Label initialsLabel = new Label(computeInitials(fullName, username));
        double fontSize = Math.max(11, size * 0.36);
        initialsLabel.setStyle("-fx-text-fill: #FFFFFF; -fx-font-weight: bold; -fx-font-size: " + fontSize + "px;");
        getChildren().add(initialsLabel);
    }

    private String computeInitials(String fullName, String username) {
        String source = (fullName != null && !fullName.isBlank()) ? fullName.trim() : username;
        if (source == null || source.isBlank()) {
            return "CS";
        }
        String[] parts = source.split("\\s+");
        if (parts.length >= 2) {
            return ("" + Character.toUpperCase(parts[0].charAt(0))
                    + Character.toUpperCase(parts[1].charAt(0)));
        }
        return source.substring(0, Math.min(2, source.length())).toUpperCase();
    }
}
