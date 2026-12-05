package com.chatterstream.service;

import com.chatterstream.model.User;

/**
 * Holds the active authenticated user session in memory.
 */
public class SessionManager {
    private User currentUser;

    public synchronized void login(User user) {
        this.currentUser = user;
    }

    public synchronized void updateCurrentUser(User user) {
        this.currentUser = user;
    }

    public synchronized void logout() {
        this.currentUser = null;
    }

    public synchronized User getCurrentUser() {
        return currentUser;
    }

    public synchronized boolean isLoggedIn() {
        return currentUser != null;
    }

    public synchronized long getCurrentUserId() {
        if (currentUser == null) {
            throw new IllegalStateException("No user is currently signed in.");
        }
        return currentUser.getId();
    }
}
