package com.chatterstream.dao;

import com.chatterstream.database.DatabaseManager;
import com.chatterstream.exception.DatabaseException;
import com.chatterstream.model.CommunityStats;
import com.chatterstream.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for User persistence and queries.
 */
public class UserDao {
    private final DatabaseManager databaseManager;

    public UserDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public User insert(User user) {
        String sql = """
                INSERT INTO users (username, email, password_hash, full_name, bio, avatar_path, avatar_color,
                                   theme_preference, notifications_enabled, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getEmail());
            ps.setString(3, user.getPasswordHash());
            ps.setString(4, user.getFullName());
            ps.setString(5, user.getBio() != null ? user.getBio() : "");
            ps.setString(6, user.getAvatarPath());
            ps.setString(7, user.getAvatarColor() != null ? user.getAvatarColor() : "#4F46E5");
            ps.setString(8, user.getThemePreference() != null ? user.getThemePreference() : "LIGHT");
            ps.setInt(9, user.isNotificationsEnabled() ? 1 : 0);
            ps.setString(10, user.getCreatedAt().toString());
            ps.setString(11, user.getUpdatedAt().toString());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    user.setId(keys.getLong(1));
                }
            }
            return user;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to insert user: " + e.getMessage(), e);
        }
    }

    public Optional<User> findById(long id, long viewerUserId) {
        String sql = """
                SELECT u.*,
                       (SELECT COUNT(*) FROM follows f WHERE f.following_id = u.id) AS followers_count,
                       (SELECT COUNT(*) FROM follows f WHERE f.follower_id = u.id) AS following_count,
                       (SELECT COUNT(*) FROM posts p WHERE p.user_id = u.id) AS posts_count,
                       EXISTS(SELECT 1 FROM follows f WHERE f.follower_id = ? AND f.following_id = u.id) AS is_following
                FROM users u
                WHERE u.id = ?
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, viewerUserId);
            ps.setLong(2, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapUserWithStats(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find user by id", e);
        }
    }

    public Optional<User> findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ? COLLATE NOCASE";
        return findSingleByString(sql, username);
    }

    public Optional<User> findByEmail(String email) {
        String sql = "SELECT * FROM users WHERE email = ? COLLATE NOCASE";
        return findSingleByString(sql, email);
    }

    public Optional<User> findByUsernameOrEmail(String identifier) {
        String sql = "SELECT * FROM users WHERE username = ? COLLATE NOCASE OR email = ? COLLATE NOCASE";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, identifier);
            ps.setString(2, identifier);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapBaseUser(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query user by identifier", e);
        }
    }

    public boolean existsByUsername(String username) {
        return existsByField("SELECT 1 FROM users WHERE username = ? COLLATE NOCASE", username);
    }

    public boolean existsByEmail(String email) {
        return existsByField("SELECT 1 FROM users WHERE email = ? COLLATE NOCASE", email);
    }

    public void updateProfile(long userId, String fullName, String bio, String avatarPath, String avatarColor, Instant updatedAt) {
        String sql = """
                UPDATE users
                SET full_name = ?, bio = ?, avatar_path = ?, avatar_color = ?, updated_at = ?
                WHERE id = ?
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, bio != null ? bio : "");
            ps.setString(3, avatarPath);
            ps.setString(4, avatarColor);
            ps.setString(5, updatedAt.toString());
            ps.setLong(6, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update user profile", e);
        }
    }

    public void updateSettings(long userId, String themePreference, boolean notificationsEnabled, Instant updatedAt) {
        String sql = """
                UPDATE users
                SET theme_preference = ?, notifications_enabled = ?, updated_at = ?
                WHERE id = ?
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, themePreference);
            ps.setInt(2, notificationsEnabled ? 1 : 0);
            ps.setString(3, updatedAt.toString());
            ps.setLong(4, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update user settings", e);
        }
    }

    public void updatePasswordHash(long userId, String passwordHash, Instant updatedAt) {
        String sql = "UPDATE users SET password_hash = ?, updated_at = ? WHERE id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, passwordHash);
            ps.setString(2, updatedAt.toString());
            ps.setLong(3, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update password", e);
        }
    }

    public List<User> findSuggestedUsers(long currentUserId, int limit) {
        String sql = """
                SELECT u.*,
                       (SELECT COUNT(*) FROM follows f WHERE f.following_id = u.id) AS followers_count,
                       (SELECT COUNT(*) FROM follows f WHERE f.follower_id = u.id) AS following_count,
                       (SELECT COUNT(*) FROM posts p WHERE p.user_id = u.id) AS posts_count,
                       0 AS is_following
                FROM users u
                WHERE u.id != ?
                  AND NOT EXISTS (
                      SELECT 1 FROM follows f WHERE f.follower_id = ? AND f.following_id = u.id
                  )
                ORDER BY followers_count DESC, posts_count DESC, u.created_at DESC
                LIMIT ?
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, currentUserId);
            ps.setLong(2, currentUserId);
            ps.setInt(3, limit);
            return executeUserListQuery(ps);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load suggested users", e);
        }
    }

    public List<User> findPopularUsers(long currentUserId, int limit) {
        String sql = """
                SELECT u.*,
                       (SELECT COUNT(*) FROM follows f WHERE f.following_id = u.id) AS followers_count,
                       (SELECT COUNT(*) FROM follows f WHERE f.follower_id = u.id) AS following_count,
                       (SELECT COUNT(*) FROM posts p WHERE p.user_id = u.id) AS posts_count,
                       EXISTS(SELECT 1 FROM follows f WHERE f.follower_id = ? AND f.following_id = u.id) AS is_following
                FROM users u
                ORDER BY followers_count DESC, posts_count DESC, u.created_at DESC
                LIMIT ?
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, currentUserId);
            ps.setInt(2, limit);
            return executeUserListQuery(ps);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load popular users", e);
        }
    }

    public List<User> searchUsers(String query, long currentUserId, int limit) {
        String sql = """
                SELECT u.*,
                       (SELECT COUNT(*) FROM follows f WHERE f.following_id = u.id) AS followers_count,
                       (SELECT COUNT(*) FROM follows f WHERE f.follower_id = u.id) AS following_count,
                       (SELECT COUNT(*) FROM posts p WHERE p.user_id = u.id) AS posts_count,
                       EXISTS(SELECT 1 FROM follows f WHERE f.follower_id = ? AND f.following_id = u.id) AS is_following
                FROM users u
                WHERE u.username LIKE ? COLLATE NOCASE
                   OR u.full_name LIKE ? COLLATE NOCASE
                ORDER BY followers_count DESC, u.username ASC
                LIMIT ?
                """;
        String pattern = "%" + query + "%";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, currentUserId);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ps.setInt(4, limit);
            return executeUserListQuery(ps);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to search users", e);
        }
    }

    public CommunityStats fetchCommunityStats() {
        String sql = """
                SELECT
                    (SELECT COUNT(*) FROM users) AS total_users,
                    (SELECT COUNT(*) FROM posts) AS total_posts,
                    (SELECT COUNT(*) FROM likes) AS total_likes,
                    (SELECT COUNT(*) FROM comments) AS total_comments
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return new CommunityStats(
                        rs.getInt("total_users"),
                        rs.getInt("total_posts"),
                        rs.getInt("total_likes"),
                        rs.getInt("total_comments")
                );
            }
            return new CommunityStats(0, 0, 0, 0);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load community statistics", e);
        }
    }

    private Optional<User> findSingleByString(String sql, String value) {
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapBaseUser(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to query user", e);
        }
    }

    private boolean existsByField(String sql, String value) {
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to check user existence", e);
        }
    }

    public static List<User> executeUserListQuery(PreparedStatement ps) throws SQLException {
        List<User> users = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(mapUserWithStats(rs));
            }
        }
        return users;
    }

    public static User mapBaseUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setFullName(rs.getString("full_name"));
        user.setBio(rs.getString("bio"));
        user.setAvatarPath(rs.getString("avatar_path"));
        user.setAvatarColor(rs.getString("avatar_color"));
        user.setThemePreference(rs.getString("theme_preference"));
        user.setNotificationsEnabled(rs.getInt("notifications_enabled") == 1);
        user.setCreatedAt(Instant.parse(rs.getString("created_at")));
        user.setUpdatedAt(Instant.parse(rs.getString("updated_at")));
        return user;
    }

    public static User mapUserWithStats(ResultSet rs) throws SQLException {
        User user = mapBaseUser(rs);
        user.setFollowersCount(rs.getInt("followers_count"));
        user.setFollowingCount(rs.getInt("following_count"));
        user.setPostsCount(rs.getInt("posts_count"));
        user.setFollowedByCurrentUser(rs.getInt("is_following") == 1);
        return user;
    }
}
