package com.chatterstream.dao;

import com.chatterstream.database.DatabaseManager;
import com.chatterstream.exception.DatabaseException;
import com.chatterstream.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;

/**
 * Data Access Object for follower/following relationships.
 */
public class FollowDao {
    private final DatabaseManager databaseManager;

    public FollowDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public boolean exists(long followerId, long followingId) {
        String sql = "SELECT 1 FROM follows WHERE follower_id = ? AND following_id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, followerId);
            ps.setLong(2, followingId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to check follow status", e);
        }
    }

    public boolean insertIfAbsent(long followerId, long followingId, Instant createdAt) {
        String sql = "INSERT OR IGNORE INTO follows (follower_id, following_id, created_at) VALUES (?, ?, ?)";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, followerId);
            ps.setLong(2, followingId);
            ps.setString(3, createdAt.toString());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to follow user", e);
        }
    }

    public boolean delete(long followerId, long followingId) {
        String sql = "DELETE FROM follows WHERE follower_id = ? AND following_id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, followerId);
            ps.setLong(2, followingId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to unfollow user", e);
        }
    }

    public List<User> findFollowers(long targetUserId, long viewerUserId) {
        String sql = """
                SELECT u.*,
                       (SELECT COUNT(*) FROM follows f2 WHERE f2.following_id = u.id) AS followers_count,
                       (SELECT COUNT(*) FROM follows f2 WHERE f2.follower_id = u.id) AS following_count,
                       (SELECT COUNT(*) FROM posts p WHERE p.user_id = u.id) AS posts_count,
                       EXISTS(SELECT 1 FROM follows f3 WHERE f3.follower_id = ? AND f3.following_id = u.id) AS is_following
                FROM follows f
                INNER JOIN users u ON f.follower_id = u.id
                WHERE f.following_id = ?
                ORDER BY f.created_at DESC
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, viewerUserId);
            ps.setLong(2, targetUserId);
            return UserDao.executeUserListQuery(ps);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load followers", e);
        }
    }

    public List<User> findFollowing(long targetUserId, long viewerUserId) {
        String sql = """
                SELECT u.*,
                       (SELECT COUNT(*) FROM follows f2 WHERE f2.following_id = u.id) AS followers_count,
                       (SELECT COUNT(*) FROM follows f2 WHERE f2.follower_id = u.id) AS following_count,
                       (SELECT COUNT(*) FROM posts p WHERE p.user_id = u.id) AS posts_count,
                       EXISTS(SELECT 1 FROM follows f3 WHERE f3.follower_id = ? AND f3.following_id = u.id) AS is_following
                FROM follows f
                INNER JOIN users u ON f.following_id = u.id
                WHERE f.follower_id = ?
                ORDER BY f.created_at DESC
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, viewerUserId);
            ps.setLong(2, targetUserId);
            return UserDao.executeUserListQuery(ps);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load following list", e);
        }
    }
}
