package com.chatterstream.dao;

import com.chatterstream.database.DatabaseManager;
import com.chatterstream.exception.DatabaseException;
import com.chatterstream.model.Post;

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
 * Data Access Object for Post persistence and feed queries.
 */
public class PostDao {
    private static final String BASE_SELECT = """
            SELECT p.id, p.user_id, p.content, p.image_path, p.media_type, p.created_at, p.updated_at, p.is_edited,
                   u.username AS author_username,
                   u.full_name AS author_full_name,
                   u.avatar_path AS author_avatar_path,
                   u.avatar_color AS author_avatar_color,
                   (SELECT COUNT(*) FROM likes l WHERE l.post_id = p.id) AS like_count,
                   (SELECT COUNT(*) FROM comments c WHERE c.post_id = p.id) AS comment_count,
                   EXISTS(SELECT 1 FROM likes l WHERE l.post_id = p.id AND l.user_id = ?) AS liked_by_viewer
            FROM posts p
            INNER JOIN users u ON p.user_id = u.id
            """;

    private final DatabaseManager databaseManager;

    public PostDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public Post insert(long userId, String content, String imagePath, Post.MediaType mediaType, Instant now) {
        String sql = "INSERT INTO posts (user_id, content, image_path, media_type, created_at, updated_at, is_edited) VALUES (?, ?, ?, ?, ?, ?, 0)";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, userId);
            ps.setString(2, content != null ? content : "");
            ps.setString(3, imagePath);
            ps.setString(4, (mediaType != null ? mediaType : Post.MediaType.NONE).name());
            ps.setString(5, now.toString());
            ps.setString(6, now.toString());
            ps.executeUpdate();

            long generatedId;
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new DatabaseException("Failed to retrieve generated post ID");
                }
                generatedId = keys.getLong(1);
            }
            return findById(generatedId, userId)
                    .orElseThrow(() -> new DatabaseException("Inserted post could not be loaded"));
        } catch (SQLException e) {
            throw new DatabaseException("Failed to create post", e);
        }
    }

    public Optional<Post> findById(long postId, long viewerUserId) {
        String sql = BASE_SELECT + " WHERE p.id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, viewerUserId);
            ps.setLong(2, postId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapPost(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to find post", e);
        }
    }

    public void updatePost(long postId, String content, String imagePath, Post.MediaType mediaType, Instant updatedAt) {
        String sql = "UPDATE posts SET content = ?, image_path = ?, media_type = ?, updated_at = ?, is_edited = 1 WHERE id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, content != null ? content : "");
            ps.setString(2, imagePath);
            ps.setString(3, (mediaType != null ? mediaType : Post.MediaType.NONE).name());
            ps.setString(4, updatedAt.toString());
            ps.setLong(5, postId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update post", e);
        }
    }

    public void deleteById(long postId) {
        String sql = "DELETE FROM posts WHERE id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, postId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete post", e);
        }
    }

    public List<Post> findHomeFeed(long viewerUserId, int limit, int offset) {
        String sql = BASE_SELECT + """
                WHERE p.user_id = ?
                   OR EXISTS (
                       SELECT 1 FROM follows f
                       WHERE f.follower_id = ? AND f.following_id = p.user_id
                   )
                ORDER BY p.created_at DESC, p.id DESC
                LIMIT ? OFFSET ?
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, viewerUserId);
            ps.setLong(2, viewerUserId);
            ps.setLong(3, viewerUserId);
            ps.setInt(4, limit);
            ps.setInt(5, offset);
            return executeList(ps);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load home feed", e);
        }
    }

    public List<Post> findExplorePosts(long viewerUserId, int limit, int offset) {
        String sql = BASE_SELECT + " ORDER BY p.created_at DESC, p.id DESC LIMIT ? OFFSET ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, viewerUserId);
            ps.setInt(2, limit);
            ps.setInt(3, offset);
            return executeList(ps);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load explore posts", e);
        }
    }

    public List<Post> findByUserId(long authorId, long viewerUserId, int limit, int offset) {
        String sql = BASE_SELECT + " WHERE p.user_id = ? ORDER BY p.created_at DESC, p.id DESC LIMIT ? OFFSET ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, viewerUserId);
            ps.setLong(2, authorId);
            ps.setInt(3, limit);
            ps.setInt(4, offset);
            return executeList(ps);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load user posts", e);
        }
    }

    public List<Post> searchPosts(String query, long viewerUserId, int limit, int offset) {
        String sql = BASE_SELECT + """
                WHERE p.content LIKE ? COLLATE NOCASE
                   OR u.username LIKE ? COLLATE NOCASE
                   OR u.full_name LIKE ? COLLATE NOCASE
                ORDER BY p.created_at DESC, p.id DESC
                LIMIT ? OFFSET ?
                """;
        String pattern = "%" + query + "%";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, viewerUserId);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
            ps.setString(4, pattern);
            ps.setInt(5, limit);
            ps.setInt(6, offset);
            return executeList(ps);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to search posts", e);
        }
    }

    public List<String> findRecentPostContents(int limit) {
        String sql = "SELECT content FROM posts ORDER BY created_at DESC LIMIT ?";
        List<String> contents = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    contents.add(rs.getString("content"));
                }
            }
            return contents;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to read recent posts for trending topics", e);
        }
    }

    private List<Post> executeList(PreparedStatement ps) throws SQLException {
        List<Post> posts = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                posts.add(mapPost(rs));
            }
        }
        return posts;
    }

    private Post mapPost(ResultSet rs) throws SQLException {
        Post post = new Post();
        post.setId(rs.getLong("id"));
        post.setUserId(rs.getLong("user_id"));
        post.setContent(rs.getString("content"));
        post.setImagePath(rs.getString("image_path"));
        String rawType = rs.getString("media_type");
        if (rawType != null && !rawType.isBlank()) {
            try {
                post.setMediaType(Post.MediaType.valueOf(rawType));
            } catch (IllegalArgumentException ignored) {
                post.setMediaType(post.getImagePath() != null ? Post.MediaType.IMAGE : Post.MediaType.NONE);
            }
        } else {
            post.setMediaType(post.getImagePath() != null ? Post.MediaType.IMAGE : Post.MediaType.NONE);
        }
        post.setCreatedAt(Instant.parse(rs.getString("created_at")));
        post.setUpdatedAt(Instant.parse(rs.getString("updated_at")));
        post.setEdited(rs.getInt("is_edited") == 1);
        post.setAuthorUsername(rs.getString("author_username"));
        post.setAuthorFullName(rs.getString("author_full_name"));
        post.setAuthorAvatarPath(rs.getString("author_avatar_path"));
        post.setAuthorAvatarColor(rs.getString("author_avatar_color"));
        post.setLikeCount(rs.getInt("like_count"));
        post.setCommentCount(rs.getInt("comment_count"));
        post.setLikedByCurrentUser(rs.getInt("liked_by_viewer") == 1);
        return post;
    }
}
