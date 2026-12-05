package com.chatterstream.util;

import com.chatterstream.exception.ValidationException;

import java.util.regex.Pattern;

/**
 * Input validation rules for accounts, profiles, posts, and comments.
 */
public final class ValidationUtil {
    public static final int MAX_POST_LENGTH = 280;
    public static final int MAX_COMMENT_LENGTH = 280;
    public static final int MAX_BIO_LENGTH = 160;

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{3,24}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern HAS_LETTER = Pattern.compile(".*[a-zA-Z].*");
    private static final Pattern HAS_DIGIT = Pattern.compile(".*\\d.*");

    private ValidationUtil() {
    }

    public static String validateUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            throw new ValidationException("Username is required.");
        }
        String trimmed = username.trim();
        if (!USERNAME_PATTERN.matcher(trimmed).matches()) {
            throw new ValidationException("Username must be 3-24 characters using letters, numbers, or underscores.");
        }
        return trimmed;
    }

    public static String validateEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            throw new ValidationException("Email address is required.");
        }
        String normalized = email.trim().toLowerCase();
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new ValidationException("Please enter a valid email address.");
        }
        return normalized;
    }

    public static void validatePassword(String password) {
        if (password == null || password.isEmpty()) {
            throw new ValidationException("Password is required.");
        }
        if (password.length() < 8) {
            throw new ValidationException("Password must be at least 8 characters long.");
        }
        if (password.length() > 72) {
            throw new ValidationException("Password must not exceed 72 characters.");
        }
        if (!HAS_LETTER.matcher(password).matches() || !HAS_DIGIT.matcher(password).matches()) {
            throw new ValidationException("Password must include at least one letter and one number.");
        }
    }

    public static String validateFullName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new ValidationException("Full name is required.");
        }
        String trimmed = fullName.trim();
        if (trimmed.length() > 60) {
            throw new ValidationException("Full name must be 60 characters or fewer.");
        }
        return trimmed;
    }

    public static String validateBio(String bio) {
        if (bio == null) {
            return "";
        }
        String trimmed = bio.trim();
        if (trimmed.length() > MAX_BIO_LENGTH) {
            throw new ValidationException("Bio must be " + MAX_BIO_LENGTH + " characters or fewer.");
        }
        return trimmed;
    }

    public static String validatePostContent(String content) {
        return validatePost(content, null);
    }

    public static String validatePost(String content, String imagePath) {
        String trimmed = content == null ? "" : content.trim();
        boolean hasImage = imagePath != null && !imagePath.trim().isEmpty();
        if (trimmed.isEmpty() && !hasImage) {
            throw new ValidationException("Write something or attach an image to publish.");
        }
        if (trimmed.length() > MAX_POST_LENGTH) {
            throw new ValidationException("Post cannot exceed " + MAX_POST_LENGTH + " characters.");
        }
        return trimmed;
    }

    public static String validateCommentContent(String content) {
        if (content == null || content.trim().isEmpty()) {
            throw new ValidationException("Comment cannot be empty.");
        }
        String trimmed = content.trim();
        if (trimmed.length() > MAX_COMMENT_LENGTH) {
            throw new ValidationException("Comment cannot exceed " + MAX_COMMENT_LENGTH + " characters.");
        }
        return trimmed;
    }
}
