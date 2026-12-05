package com.chatterstream.service;

import com.chatterstream.dao.CommentDao;
import com.chatterstream.dao.LikeDao;
import com.chatterstream.dao.NotificationDao;
import com.chatterstream.dao.PostDao;
import com.chatterstream.dao.UserDao;
import com.chatterstream.exception.AuthorizationException;
import com.chatterstream.exception.ValidationException;
import com.chatterstream.model.Comment;
import com.chatterstream.model.CommunityStats;
import com.chatterstream.model.Notification;
import com.chatterstream.model.Post;
import com.chatterstream.model.TrendingTopic;
import com.chatterstream.model.User;
import com.chatterstream.util.MediaStorageUtil;
import com.chatterstream.util.ValidationUtil;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Business logic for posts, likes, comments, feeds, trending topics, and stats.
 */
public class PostService {
    private static final Pattern HASHTAG_PATTERN = Pattern.compile("(?<!\\w)#[A-Za-z0-9_]{2,30}");

    private final PostDao postDao;
    private final LikeDao likeDao;
    private final CommentDao commentDao;
    private final UserDao userDao;
    private final NotificationDao notificationDao;
    private final Path mediaDirectory;

    public PostService(PostDao postDao,
                       LikeDao likeDao,
                       CommentDao commentDao,
                       UserDao userDao,
                       NotificationDao notificationDao,
                       Path mediaDirectory) {
        this.postDao = postDao;
        this.likeDao = likeDao;
        this.commentDao = commentDao;
        this.userDao = userDao;
        this.notificationDao = notificationDao;
        this.mediaDirectory = mediaDirectory;
    }

    public Post createPost(long userId, String content) {
        return createPost(userId, content, null, Post.MediaType.NONE);
    }

    public Post createPost(long userId, String content, String sourceMediaPath) {
        return createPost(userId, content, sourceMediaPath, Post.MediaType.IMAGE);
    }

    public Post createPost(long userId, String content, String sourceMediaPath, Post.MediaType requestedType) {
        String validContent = ValidationUtil.validatePost(content, sourceMediaPath);
        String storedMediaPath = MediaStorageUtil.storePostMedia(sourceMediaPath, mediaDirectory);
        Post.MediaType resolvedType = MediaStorageUtil.resolveMediaType(storedMediaPath, requestedType);
        return postDao.insert(userId, validContent, storedMediaPath, resolvedType, Instant.now());
    }

    public Post editPost(long postId, long requestingUserId, String newContent) {
        Post existing = postDao.findById(postId, requestingUserId)
                .orElseThrow(() -> new ValidationException("Post not found."));
        return editPost(postId, requestingUserId, newContent, existing.getImagePath(), existing.getMediaType());
    }

    public Post editPost(long postId, long requestingUserId, String newContent, String mediaPath) {
        return editPost(postId, requestingUserId, newContent, mediaPath, Post.MediaType.IMAGE);
    }

    public Post editPost(long postId, long requestingUserId, String newContent, String mediaPath, Post.MediaType requestedType) {
        Post existing = postDao.findById(postId, requestingUserId)
                .orElseThrow(() -> new ValidationException("Post not found."));
        if (existing.getUserId() != requestingUserId) {
            throw new AuthorizationException("You can only edit your own posts.");
        }
        String validContent = ValidationUtil.validatePost(newContent, mediaPath);
        String storedMediaPath = MediaStorageUtil.storePostMedia(mediaPath, mediaDirectory);
        Post.MediaType resolvedType = MediaStorageUtil.resolveMediaType(storedMediaPath, requestedType);
        postDao.updatePost(postId, validContent, storedMediaPath, resolvedType, Instant.now());
        return postDao.findById(postId, requestingUserId)
                .orElseThrow(() -> new ValidationException("Post not found after update."));
    }

    public void deletePost(long postId, long requestingUserId) {
        Post existing = postDao.findById(postId, requestingUserId)
                .orElseThrow(() -> new ValidationException("Post not found."));
        if (existing.getUserId() != requestingUserId) {
            throw new AuthorizationException("You can only delete your own posts.");
        }
        postDao.deleteById(postId);
    }

    public List<Post> getHomeFeed(long viewerUserId, int limit, int offset) {
        return postDao.findHomeFeed(viewerUserId, limit, offset);
    }

    public List<Post> getExplorePosts(long viewerUserId, int limit, int offset) {
        return postDao.findExplorePosts(viewerUserId, limit, offset);
    }

    public List<Post> getUserPosts(long authorId, long viewerUserId, int limit, int offset) {
        return postDao.findByUserId(authorId, viewerUserId, limit, offset);
    }

    public List<Post> searchPosts(String query, long viewerUserId, int limit, int offset) {
        if (query == null || query.trim().isEmpty()) {
            return getExplorePosts(viewerUserId, limit, offset);
        }
        return postDao.searchPosts(query.trim(), viewerUserId, limit, offset);
    }

    public Post toggleLike(long postId, long userId) {
        Post post = postDao.findById(postId, userId)
                .orElseThrow(() -> new ValidationException("Post not found."));

        if (likeDao.exists(postId, userId)) {
            likeDao.delete(postId, userId);
        } else {
            boolean inserted = likeDao.insertIfAbsent(postId, userId, Instant.now());
            if (inserted && post.getUserId() != userId) {
                notifyUser(post.getUserId(), userId, Notification.Type.LIKE, postId,
                        "liked your post");
            }
        }
        return postDao.findById(postId, userId).orElse(post);
    }

    public Comment addComment(long postId, long userId, String content) {
        Post post = postDao.findById(postId, userId)
                .orElseThrow(() -> new ValidationException("Post not found."));
        String validContent = ValidationUtil.validateCommentContent(content);

        Comment saved = commentDao.insert(postId, userId, validContent, Instant.now());
        if (post.getUserId() != userId) {
            notifyUser(post.getUserId(), userId, Notification.Type.COMMENT, postId,
                    "commented on your post");
        }
        return saved;
    }

    public List<Comment> getComments(long postId) {
        return commentDao.findByPostId(postId);
    }

    public void deleteComment(long commentId, long requestingUserId) {
        Comment comment = commentDao.findById(commentId)
                .orElseThrow(() -> new ValidationException("Comment not found."));
        if (comment.getUserId() != requestingUserId) {
            throw new AuthorizationException("You can only delete your own comments.");
        }
        commentDao.deleteById(commentId);
    }

    public List<TrendingTopic> getTrendingTopics(int limit) {
        List<String> contents = postDao.findRecentPostContents(300);
        Map<String, Integer> counts = new HashMap<>();
        Map<String, String> displayTag = new HashMap<>();

        for (String content : contents) {
            if (content == null) {
                continue;
            }
            Matcher matcher = HASHTAG_PATTERN.matcher(content);
            while (matcher.find()) {
                String rawTag = matcher.group();
                String key = rawTag.toLowerCase();
                counts.merge(key, 1, Integer::sum);
                displayTag.putIfAbsent(key, rawTag);
            }
        }

        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .map(entry -> new TrendingTopic(displayTag.get(entry.getKey()), entry.getValue()))
                .toList();
    }

    public CommunityStats getCommunityStats() {
        return userDao.fetchCommunityStats();
    }

    private void notifyUser(long recipientId, long actorId, Notification.Type type, Long postId, String actionText) {
        User recipient = userDao.findById(recipientId, actorId).orElse(null);
        User actor = userDao.findById(actorId, actorId).orElse(null);
        if (recipient == null || actor == null || !recipient.isNotificationsEnabled()) {
            return;
        }
        String message = "@" + actor.getUsername() + " " + actionText;
        notificationDao.insert(recipientId, actorId, type, postId, message, Instant.now());
    }
}
