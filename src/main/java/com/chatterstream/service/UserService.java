package com.chatterstream.service;

import com.chatterstream.dao.FollowDao;
import com.chatterstream.dao.NotificationDao;
import com.chatterstream.dao.UserDao;
import com.chatterstream.exception.ValidationException;
import com.chatterstream.model.Notification;
import com.chatterstream.model.User;
import com.chatterstream.util.ValidationUtil;

import java.time.Instant;
import java.util.List;

/**
 * Business logic for user profiles, follows, discovery, and settings.
 */
public class UserService {
    private final UserDao userDao;
    private final FollowDao followDao;
    private final NotificationDao notificationDao;
    private final SessionManager sessionManager;

    public UserService(UserDao userDao,
                       FollowDao followDao,
                       NotificationDao notificationDao,
                       SessionManager sessionManager) {
        this.userDao = userDao;
        this.followDao = followDao;
        this.notificationDao = notificationDao;
        this.sessionManager = sessionManager;
    }

    public User getProfile(long targetUserId, long viewerUserId) {
        return userDao.findById(targetUserId, viewerUserId)
                .orElseThrow(() -> new ValidationException("User profile not found."));
    }

    public User updateProfile(long userId, String fullName, String bio, String avatarPath, String avatarColor) {
        String validFullName = ValidationUtil.validateFullName(fullName);
        String validBio = ValidationUtil.validateBio(bio);
        String safeColor = (avatarColor == null || avatarColor.isBlank()) ? "#4F46E5" : avatarColor.trim();
        String safePath = (avatarPath == null || avatarPath.isBlank()) ? null : avatarPath.trim();

        userDao.updateProfile(userId, validFullName, validBio, safePath, safeColor, Instant.now());
        User updated = getProfile(userId, userId);
        if (sessionManager.isLoggedIn() && sessionManager.getCurrentUserId() == userId) {
            sessionManager.updateCurrentUser(updated);
        }
        return updated;
    }

    public User updateSettings(long userId, String themePreference, boolean notificationsEnabled) {
        String theme = "DARK".equalsIgnoreCase(themePreference) ? "DARK" : "LIGHT";
        userDao.updateSettings(userId, theme, notificationsEnabled, Instant.now());
        User updated = getProfile(userId, userId);
        if (sessionManager.isLoggedIn() && sessionManager.getCurrentUserId() == userId) {
            sessionManager.updateCurrentUser(updated);
        }
        return updated;
    }

    public boolean toggleFollow(long followerId, long targetUserId) {
        if (followerId == targetUserId) {
            throw new ValidationException("You cannot follow yourself.");
        }
        User target = userDao.findById(targetUserId, followerId)
                .orElseThrow(() -> new ValidationException("User not found."));

        if (followDao.exists(followerId, targetUserId)) {
            followDao.delete(followerId, targetUserId);
            return false;
        } else {
            boolean inserted = followDao.insertIfAbsent(followerId, targetUserId, Instant.now());
            if (inserted && target.isNotificationsEnabled()) {
                User actor = userDao.findById(followerId, followerId).orElse(null);
                if (actor != null) {
                    notificationDao.insert(
                            targetUserId,
                            followerId,
                            Notification.Type.FOLLOW,
                            null,
                            "@" + actor.getUsername() + " started following you",
                            Instant.now()
                    );
                }
            }
            return true;
        }
    }

    public List<User> getFollowers(long targetUserId, long viewerUserId) {
        return followDao.findFollowers(targetUserId, viewerUserId);
    }

    public List<User> getFollowing(long targetUserId, long viewerUserId) {
        return followDao.findFollowing(targetUserId, viewerUserId);
    }

    public List<User> getSuggestedUsers(long currentUserId, int limit) {
        return userDao.findSuggestedUsers(currentUserId, limit);
    }

    public List<User> getPopularUsers(long currentUserId, int limit) {
        return userDao.findPopularUsers(currentUserId, limit);
    }

    public List<User> searchUsers(String query, long currentUserId, int limit) {
        if (query == null || query.trim().isEmpty()) {
            return getPopularUsers(currentUserId, limit);
        }
        return userDao.searchUsers(query.trim(), currentUserId, limit);
    }
}
