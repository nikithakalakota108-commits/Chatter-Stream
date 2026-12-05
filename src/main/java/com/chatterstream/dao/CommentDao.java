package com.chatterstream.dao;

import com.chatterstream.database.DatabaseManager;
import com.chatterstream.exception.DatabaseException;
import com.chatterstream.model.Comment;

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
 * Data Access Object for comments on posts.
 */
public class CommentDao {
    private static final String BASE_SELECT = """
            SELECT c.id, c.post_id, c.user_id, c.content, c.created_at,
                   u.username AS author_username,
                   u.full_name AS author_full_name,
                   u.avatar_path AS author_avatar_path,
                   u.avatar_color AS author_avatar_color
            FROM comments c
            INNER JOIN users u ON c.user_id = u.id
            """;

    private final DatabaseManager databaseManager;

    public CommentDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public Comment insert(long postId, long userId, String content, Instant createdAt) {
        String sql = "INSERT INTO comments (post_id, user_id, content, created_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, postId);
            ps.setLong(2, userId);
            ps.setString(3, content);
            ps.setString(4, createdAt.toString());
            ps.executeUpdate();

            long id;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DatabaseException("Failed to retrieve generated comment ID");
                }
                id = keys.getLong(1);
            }
            return findById(id)
                    .orElseThrow(() -> new DatabaseException("Inserted comment could not be loaded"));
        } catch (SQLException e) {
            throw new DatabaseException("Failed to create comment", e);
        }
    }

    public Optional<Comment> findById(long commentId) {
        String sql = BASE_SELECT + " WHERE c.id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, commentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapComment(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find comment", e);
        }
    }

    public List<Comment> findByPostId(long postId) {
        String sql = BASE_SELECT + " WHERE c.post_id = ? ORDER BY c.created_at ASC, c.id ASC";
        List<Comment> comments = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, postId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    comments.add(mapComment(rs));
                }
            }
            return comments;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load comments", e);
        }
    }

    public void deleteById(long commentId) {
        String sql = "DELETE FROM comments WHERE id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, commentId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete comment", e);
        }
    }

    private Comment mapComment(ResultSet rs) throws SQLException {
        Comment comment = new Comment();
        comment.setId(rs.getLong("id"));
        comment.setPostId(rs.getLong("post_id"));
        comment.setUserId(rs.getLong("user_id"));
        comment.setContent(rs.getString("content"));
        comment.setCreatedAt(Instant.parse(rs.getString("created_at")));
        comment.setAuthorUsername(rs.getString("author_username"));
        comment.setAuthorFullName(rs.getString("author_full_name"));
        comment.setAuthorAvatarPath(rs.getString("author_avatar_path"));
        comment.setAuthorAvatarColor(rs.getString("author_avatar_color"));
        return comment;
    }
}
