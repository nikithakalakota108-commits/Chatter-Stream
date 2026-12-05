package com.chatterstream.dao;

import com.chatterstream.database.DatabaseManager;
import com.chatterstream.exception.DatabaseException;
import com.chatterstream.model.Notification;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for notifications.
 */
public class NotificationDao {
    private final DatabaseManager databaseManager;

    public NotificationDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public Notification insert(long recipientId, long actorId, Notification.Type type, Long postId, String message, Instant createdAt) {
        String sql = """
                INSERT INTO notifications (recipient_id, actor_id, type, post_id, message, is_read, created_at)
                VALUES (?, ?, ?, ?, ?, 0, ?)
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, recipientId);
            ps.setLong(2, actorId);
            ps.setString(3, type.name());
            if (postId != null) {
                ps.setLong(4, postId);
            } else {
                ps.setNull(4, Types.INTEGER);
            }
            ps.setString(5, message);
            ps.setString(6, createdAt.toString());
            ps.executeUpdate();

            Notification notification = new Notification();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    notification.setId(keys.getLong(1));
                }
            }
            notification.setRecipientId(recipientId);
            notification.setActorId(actorId);
            notification.setType(type);
            notification.setPostId(postId);
            notification.setMessage(message);
            notification.setRead(false);
            notification.setCreatedAt(createdAt);
            return notification;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to create notification", e);
        }
    }

    public List<Notification> findByRecipientId(long recipientId, int limit) {
        String sql = """
                SELECT n.*,
                       u.username AS actor_username,
                       u.full_name AS actor_full_name,
                       u.avatar_path AS actor_avatar_path,
                       u.avatar_color AS actor_avatar_color
                FROM notifications n
                INNER JOIN users u ON n.actor_id = u.id
                WHERE n.recipient_id = ?
                ORDER BY n.created_at DESC, n.id DESC
                LIMIT ?
                """;
        List<Notification> list = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, recipientId);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapNotification(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load notifications", e);
        }
    }

    public int countUnread(long recipientId) {
        String sql = "SELECT COUNT(*) FROM notifications WHERE recipient_id = ? AND is_read = 0";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, recipientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count unread notifications", e);
        }
    }

    public void markAsRead(long notificationId, long recipientId) {
        String sql = "UPDATE notifications SET is_read = 1 WHERE id = ? AND recipient_id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, notificationId);
            ps.setLong(2, recipientId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to mark notification as read", e);
        }
    }

    public void markAllAsRead(long recipientId) {
        String sql = "UPDATE notifications SET is_read = 1 WHERE recipient_id = ? AND is_read = 0";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, recipientId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to mark all notifications as read", e);
        }
    }

    private Notification mapNotification(ResultSet rs) throws SQLException {
        Notification notification = new Notification();
        notification.setId(rs.getLong("id"));
        notification.setRecipientId(rs.getLong("recipient_id"));
        notification.setActorId(rs.getLong("actor_id"));
        notification.setType(Notification.Type.valueOf(rs.getString("type")));
        long postIdVal = rs.getLong("post_id");
        notification.setPostId(rs.wasNull() ? null : postIdVal);
        notification.setMessage(rs.getString("message"));
        notification.setRead(rs.getInt("is_read") == 1);
        notification.setCreatedAt(Instant.parse(rs.getString("created_at")));
        notification.setActorUsername(rs.getString("actor_username"));
        notification.setActorFullName(rs.getString("actor_full_name"));
        notification.setActorAvatarPath(rs.getString("actor_avatar_path"));
        notification.setActorAvatarColor(rs.getString("actor_avatar_color"));
        return notification;
    }
}
