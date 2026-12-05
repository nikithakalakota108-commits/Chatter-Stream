package com.chatterstream.model;

import java.time.Instant;

/**
 * Represents a user notification (FOLLOW, LIKE, COMMENT).
 */
public class Notification {
    public enum Type {
        FOLLOW,
        LIKE,
        COMMENT
    }

    private long id;
    private long recipientId;
    private long actorId;
    private Type type;
    private Long postId;
    private String message;
    private boolean read;
    private Instant createdAt;

    // Joined actor details
    private String actorUsername;
    private String actorFullName;
    private String actorAvatarPath;
    private String actorAvatarColor;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(long recipientId) {
        this.recipientId = recipientId;
    }

    public long getActorId() {
        return actorId;
    }

    public void setActorId(long actorId) {
        this.actorId = actorId;
    }

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public Long getPostId() {
        return postId;
    }

    public void setPostId(Long postId) {
        this.postId = postId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public String getActorUsername() {
        return actorUsername;
    }

    public void setActorUsername(String actorUsername) {
        this.actorUsername = actorUsername;
    }

    public String getActorFullName() {
        return actorFullName;
    }

    public void setActorFullName(String actorFullName) {
        this.actorFullName = actorFullName;
    }

    public String getActorAvatarPath() {
        return actorAvatarPath;
    }

    public void setActorAvatarPath(String actorAvatarPath) {
        this.actorAvatarPath = actorAvatarPath;
    }

    public String getActorAvatarColor() {
        return actorAvatarColor;
    }

    public void setActorAvatarColor(String actorAvatarColor) {
        this.actorAvatarColor = actorAvatarColor;
    }
}
