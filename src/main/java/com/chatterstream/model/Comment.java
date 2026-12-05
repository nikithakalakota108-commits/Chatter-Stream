package com.chatterstream.model;

import java.time.Instant;

/**
 * Represents a comment on a post.
 */
public class Comment {
    private long id;
    private long postId;
    private long userId;
    private String content;
    private Instant createdAt;

    // Joined display fields
    private String authorUsername;
    private String authorFullName;
    private String authorAvatarPath;
    private String authorAvatarColor;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getPostId() {
        return postId;
    }

    public void setPostId(long postId) {
        this.postId = postId;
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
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
}
