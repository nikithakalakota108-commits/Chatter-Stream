package com.chatterstream.model;

import java.time.Instant;

/**
 * Represents a microblog post (up to 280 characters) with optional photo, reel, or video media.
 */
public class Post {
    public enum MediaType {
        NONE,
        IMAGE,
        REEL,
        VIDEO
    }

    private long id;
    private long userId;
    private String content;
    private String imagePath;
    private MediaType mediaType = MediaType.NONE;
    private Instant createdAt;
    private Instant updatedAt;
    private boolean edited;

    // Joined display fields
    private String authorUsername;
    private String authorFullName;
    private String authorAvatarPath;
    private String authorAvatarColor;
    private int likeCount;
    private int commentCount;
    private boolean likedByCurrentUser;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public MediaType getMediaType() {
        return mediaType;
    }

    public void setMediaType(MediaType mediaType) {
        this.mediaType = mediaType == null ? MediaType.NONE : mediaType;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isEdited() {
        return edited;
    }

    public void setEdited(boolean edited) {
        this.edited = edited;
    }

    public String getAuthorUsername() {
        return authorUsername;
    }

    public void setAuthorUsername(String authorUsername) {
        this.authorUsername = authorUsername;
    }

    public String getAuthorFullName() {
        return authorFullName;
    }

    public void setAuthorFullName(String authorFullName) {
        this.authorFullName = authorFullName;
    }

    public String getAuthorAvatarPath() {
        return authorAvatarPath;
    }

    public void setAuthorAvatarPath(String authorAvatarPath) {
        this.authorAvatarPath = authorAvatarPath;
    }

    public String getAuthorAvatarColor() {
        return authorAvatarColor;
    }

    public void setAuthorAvatarColor(String authorAvatarColor) {
        this.authorAvatarColor = authorAvatarColor;
    }

    public int getLikeCount() {
        return likeCount;
    }

    public void setLikeCount(int likeCount) {
        this.likeCount = likeCount;
    }

    public int getCommentCount() {
        return commentCount;
    }

    public void setCommentCount(int commentCount) {
        this.commentCount = commentCount;
    }

    public boolean isLikedByCurrentUser() {
        return likedByCurrentUser;
    }

    public void setLikedByCurrentUser(boolean likedByCurrentUser) {
        this.likedByCurrentUser = likedByCurrentUser;
    }
}
