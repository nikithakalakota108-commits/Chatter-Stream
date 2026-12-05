package com.chatterstream.service;

import com.chatterstream.dao.UserDao;
import com.chatterstream.exception.AuthenticationException;
import com.chatterstream.exception.ValidationException;
import com.chatterstream.model.User;
import com.chatterstream.util.PasswordUtil;
import com.chatterstream.util.ValidationUtil;

import java.time.Instant;
import java.util.List;

/**
 * Handles user registration, login authentication, password changes, and logout.
 */
public class AuthService {
    private static final List<String> AVATAR_COLORS = List.of(
            "#4F46E5", "#0EA5E9", "#10B981", "#F59E0B",
            "#EC4899", "#8B5CF6", "#14B8A6", "#EF4444"
    );

    private final UserDao userDao;
    private final SessionManager sessionManager;

    public AuthService(UserDao userDao, SessionManager sessionManager) {
        this.userDao = userDao;
        this.sessionManager = sessionManager;
    }

    public User register(String username, String email, String fullName, String password, String confirmPassword) {
        String validUsername = ValidationUtil.validateUsername(username);
        String validEmail = ValidationUtil.validateEmail(email);
        String validFullName = ValidationUtil.validateFullName(fullName);
        ValidationUtil.validatePassword(password);

        if (confirmPassword == null || !password.equals(confirmPassword)) {
            throw new ValidationException("Passwords do not match.");
        }
        if (userDao.existsByUsername(validUsername)) {
            throw new ValidationException("That username is already taken.");
        }
        if (userDao.existsByEmail(validEmail)) {
            throw new ValidationException("An account with that email already exists.");
        }

        Instant now = Instant.now();
        User user = new User();
        user.setUsername(validUsername);
        user.setEmail(validEmail);
        user.setFullName(validFullName);
        user.setPasswordHash(PasswordUtil.hashPassword(password));
        user.setBio("");
        user.setAvatarColor(pickAvatarColor(validUsername));
        user.setThemePreference("LIGHT");
        user.setNotificationsEnabled(true);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        User saved = userDao.insert(user);
        sessionManager.login(saved);
        return saved;
    }

    public User login(String usernameOrEmail, String password) {
        if (usernameOrEmail == null || usernameOrEmail.trim().isEmpty()) {
            throw new ValidationException("Username or email is required.");
        }
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Password is required.");
        }

        User user = userDao.findByUsernameOrEmail(usernameOrEmail.trim())
                .orElseThrow(() -> new AuthenticationException("Invalid username/email or password."));

        if (!PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            throw new AuthenticationException("Invalid username/email or password.");
        }

        User fullUser = userDao.findById(user.getId(), user.getId()).orElse(user);
        sessionManager.login(fullUser);
        return fullUser;
    }

    public void changePassword(long userId, String currentPassword, String newPassword, String confirmNewPassword) {
        if (currentPassword == null || currentPassword.isEmpty()) {
            throw new ValidationException("Current password is required.");
        }
        ValidationUtil.validatePassword(newPassword);
        if (!newPassword.equals(confirmNewPassword)) {
            throw new ValidationException("New passwords do not match.");
        }

        User user = userDao.findById(userId, userId)
                .orElseThrow(() -> new AuthenticationException("User account not found."));

        if (!PasswordUtil.verifyPassword(currentPassword, user.getPasswordHash())) {
            throw new AuthenticationException("Current password is incorrect.");
        }

        userDao.updatePasswordHash(userId, PasswordUtil.hashPassword(newPassword), Instant.now());
    }

    public void logout() {
        sessionManager.logout();
    }

    private String pickAvatarColor(String username) {
        int index = Math.abs(username.toLowerCase().hashCode()) % AVATAR_COLORS.size();
        return AVATAR_COLORS.get(index);
    }
}
