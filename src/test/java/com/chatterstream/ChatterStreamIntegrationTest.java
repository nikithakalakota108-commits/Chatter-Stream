package com.chatterstream;

import com.chatterstream.database.DatabaseManager;
import com.chatterstream.exception.AuthenticationException;
import com.chatterstream.exception.AuthorizationException;
import com.chatterstream.exception.ValidationException;
import com.chatterstream.model.Comment;
import com.chatterstream.model.CommunityStats;
import com.chatterstream.model.Notification;
import com.chatterstream.model.Post;
import com.chatterstream.model.TrendingTopic;
import com.chatterstream.model.User;
import com.chatterstream.service.ServiceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChatterStreamIntegrationTest {

    private Path tempDir;
    private Path dbPath;
    private ServiceContext services;

    @BeforeEach
    void setUp() throws IOException {
        tempDir = Files.createTempDirectory("chatterstream-test-");
        dbPath = tempDir.resolve("chatterstream-test.db");
        services = new ServiceContext(new DatabaseManager(dbPath));
    }

    @AfterEach
    void tearDown() throws Exception {
        try (Connection conn = services.getDatabaseManager().getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA journal_mode = DELETE;");
        } catch (Exception ignored) {
        }
        System.gc();
        for (int attempt = 0; attempt < 5; attempt++) {
            try (var walk = Files.walk(tempDir)) {
                walk.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException ignored) {
                    }
                });
            }
            if (!Files.exists(tempDir)) {
                break;
            }
            Thread.sleep(40);
        }
    }

    @Test
    void databaseInitializesWithForeignKeysAndDedicatedDefaultPath() throws Exception {
        assertTrue(Files.exists(dbPath));
        Path defaultPath = DatabaseManager.resolveDefaultDatabasePath();
        assertFalse(defaultPath.toString().contains("target"),
                "Default database path must not reside in temporary build folders");

        try (Connection conn = services.getDatabaseManager().getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA foreign_keys;")) {
            assertTrue(rs.next());
            assertEquals(1, rs.getInt(1), "SQLite foreign keys must be enabled on every connection");
        }
    }

    @Test
    void registrationLoginPasswordHashAndPersistenceAcrossRestart() {
        User alice = services.getAuthService().register(
                "alice_dev", "Alice@Example.com", "Alice Verma", "Pass1234", "Pass1234");
        assertNotEquals("Pass1234", alice.getPasswordHash());
        assertTrue(alice.getPasswordHash().startsWith("$2a$"));
        assertTrue(services.getSessionManager().isLoggedIn());

        // Duplicate username (case-insensitive) and email rejected
        assertThrows(ValidationException.class, () ->
                services.getAuthService().register("ALICE_DEV", "other@example.com", "Other", "Pass1234", "Pass1234"));
        assertThrows(ValidationException.class, () ->
                services.getAuthService().register("bob_dev", "alice@example.com", "Bob", "Pass1234", "Pass1234"));

        // Logout and restart ServiceContext on same SQLite file
        services.getAuthService().logout();
        assertFalse(services.getSessionManager().isLoggedIn());

        ServiceContext restarted = new ServiceContext(new DatabaseManager(dbPath));
        assertThrows(AuthenticationException.class, () ->
                restarted.getAuthService().login("alice_dev", "WrongPass1"));

        User loggedInByEmail = restarted.getAuthService().login("ALICE@example.com", "Pass1234");
        assertEquals(alice.getId(), loggedInByEmail.getId());
        assertEquals("Alice Verma", loggedInByEmail.getFullName());

        // Change password and verify
        restarted.getAuthService().changePassword(alice.getId(), "Pass1234", "NewPass99", "NewPass99");
        restarted.getAuthService().logout();
        assertThrows(AuthenticationException.class, () ->
                restarted.getAuthService().login("alice_dev", "Pass1234"));
        assertNotNull(restarted.getAuthService().login("alice_dev", "NewPass99"));
    }

    @Test
    void postsLikesCommentsOwnershipAndTrendingTopics() {
        User alice = services.getAuthService().register(
                "alice", "alice@test.com", "Alice", "Secret123", "Secret123");
        User bob = services.getAuthService().register(
                "bob", "bob@test.com", "Bob", "Secret123", "Secret123");

        // Enforce 280 char limit and non-empty
        assertThrows(ValidationException.class, () ->
                services.getPostService().createPost(alice.getId(), "   "));
        String tooLong = "a".repeat(281);
        assertThrows(ValidationException.class, () ->
                services.getPostService().createPost(alice.getId(), tooLong));

        Post post = services.getPostService().createPost(
                alice.getId(), "Hello #JavaFX and #SQLite! #JavaFX rocks.");
        assertEquals(alice.getId(), post.getUserId());

        // Bob cannot edit or delete Alice's post
        assertThrows(AuthorizationException.class, () ->
                services.getPostService().editPost(post.getId(), bob.getId(), "Hacked"));
        assertThrows(AuthorizationException.class, () ->
                services.getPostService().deletePost(post.getId(), bob.getId()));

        // Alice can edit
        Post edited = services.getPostService().editPost(
                post.getId(), alice.getId(), "Updated #JavaFX post!");
        assertTrue(edited.isEdited());
        assertEquals("Updated #JavaFX post!", edited.getContent());

        // Bob likes & unlikes (duplicate prevented, notification created)
        Post liked = services.getPostService().toggleLike(post.getId(), bob.getId());
        assertEquals(1, liked.getLikeCount());
        assertTrue(liked.isLikedByCurrentUser());

        Post unliked = services.getPostService().toggleLike(post.getId(), bob.getId());
        assertEquals(0, unliked.getLikeCount());
        assertFalse(unliked.isLikedByCurrentUser());

        // Bob comments; Alice cannot delete Bob's comment; Bob can delete it
        Comment comment = services.getPostService().addComment(post.getId(), bob.getId(), "Nice post!");
        assertEquals(1, services.getPostService().getComments(post.getId()).size());
        assertThrows(AuthorizationException.class, () ->
                services.getPostService().deleteComment(comment.getId(), alice.getId()));
        services.getPostService().deleteComment(comment.getId(), bob.getId());
        assertEquals(0, services.getPostService().getComments(post.getId()).size());

        // Trending & Stats
        List<TrendingTopic> topics = services.getPostService().getTrendingTopics(5);
        assertEquals(1, topics.size());
        assertEquals("#JavaFX", topics.get(0).tag());
        assertEquals(1, topics.get(0).postCount());

        CommunityStats stats = services.getPostService().getCommunityStats();
        assertEquals(2, stats.totalUsers());
        assertEquals(1, stats.totalPosts());

        // Alice deletes her post
        services.getPostService().deletePost(post.getId(), alice.getId());
        assertEquals(0, services.getPostService().getExplorePosts(alice.getId(), 10, 0).size());
    }

    @Test
    void followingFeedProfilesAndNotifications() {
        User alice = services.getAuthService().register(
                "alice", "alice@test.com", "Alice", "Secret123", "Secret123");
        User bob = services.getAuthService().register(
                "bob", "bob@test.com", "Bob", "Secret123", "Secret123");

        // Self-follow forbidden
        assertThrows(ValidationException.class, () ->
                services.getUserService().toggleFollow(alice.getId(), alice.getId()));

        // Alice follows Bob
        assertTrue(services.getUserService().toggleFollow(alice.getId(), bob.getId()));
        assertEquals(1, services.getUserService().getFollowers(bob.getId(), alice.getId()).size());
        assertEquals(1, services.getUserService().getFollowing(alice.getId(), alice.getId()).size());

        // Bob posts -> appears in Alice's Home Feed
        Post bobPost = services.getPostService().createPost(bob.getId(), "Bob's first thought #ChatterStream");
        List<Post> aliceHome = services.getPostService().getHomeFeed(alice.getId(), 20, 0);
        assertEquals(1, aliceHome.size());
        assertEquals(bobPost.getId(), aliceHome.get(0).getId());

        // Alice likes & comments on Bob's post -> Bob receives FOLLOW, LIKE, COMMENT notifications
        services.getPostService().toggleLike(bobPost.getId(), alice.getId());
        services.getPostService().addComment(bobPost.getId(), alice.getId(), "Great thought!");

        assertEquals(3, services.getNotificationService().getUnreadCount(bob.getId()));
        List<Notification> bobNotifs = services.getNotificationService().getNotifications(bob.getId(), 20);
        assertEquals(3, bobNotifs.size());

        services.getNotificationService().markAsRead(bobNotifs.get(0).getId(), bob.getId());
        assertEquals(2, services.getNotificationService().getUnreadCount(bob.getId()));

        services.getNotificationService().markAllAsRead(bob.getId());
        assertEquals(0, services.getNotificationService().getUnreadCount(bob.getId()));

        // Edit profile & settings persistence
        User updatedAlice = services.getUserService().updateProfile(
                alice.getId(), "Alice Updated", "JavaFX & SQLite builder", null, "#0EA5E9");
        assertEquals("Alice Updated", updatedAlice.getFullName());
        assertEquals("JavaFX & SQLite builder", updatedAlice.getBio());

        User updatedSettings = services.getUserService().updateSettings(alice.getId(), "DARK", false);
        assertEquals("DARK", updatedSettings.getThemePreference());
        assertFalse(updatedSettings.isNotificationsEnabled());

        // Unfollow Bob -> Alice's Home Feed no longer includes Bob's posts
        assertFalse(services.getUserService().toggleFollow(alice.getId(), bob.getId()));
        assertTrue(services.getPostService().getHomeFeed(alice.getId(), 20, 0).isEmpty());
    }

    @Test
    void imagePostsPersistAndMigrateLegacyDatabase() throws Exception {
        User alice = services.getAuthService().register(
                "alice_img", "alice_img@test.com", "Alice Photo", "Secret123", "Secret123");

        // Create a dummy PNG file on disk
        Path sourceImage = tempDir.resolve("sample.png");
        Files.write(sourceImage, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});

        // Image-only post (empty text) and text+image post
        Post photoOnly = services.getPostService().createPost(alice.getId(), "", sourceImage.toString());
        assertNotNull(photoOnly.getImagePath());
        assertTrue(Files.exists(Path.of(photoOnly.getImagePath())));
        assertNotEquals(sourceImage.toAbsolutePath().toString(), photoOnly.getImagePath(),
                "Image should be copied to dedicated media directory");

        Post textAndPhoto = services.getPostService().createPost(
                alice.getId(), "Sunset shot #Photography", sourceImage.toString());
        assertEquals("Sunset shot #Photography", textAndPhoto.getContent());
        assertNotNull(textAndPhoto.getImagePath());

        // Edit post to remove image while keeping text
        Post updated = services.getPostService().editPost(
                textAndPhoto.getId(), alice.getId(), "Sunset shot (text only)", null);
        assertNull(updated.getImagePath());
        assertEquals("Sunset shot (text only)", updated.getContent());

        // Verify persistence after reopening ServiceContext
        ServiceContext restarted = new ServiceContext(new DatabaseManager(dbPath));
        List<Post> feed = restarted.getPostService().getHomeFeed(alice.getId(), 10, 0);
        assertEquals(2, feed.size());
        assertTrue(feed.stream().anyMatch(p -> p.getId() == photoOnly.getId() && p.getImagePath() != null));

        // Verify legacy DB without image_path migrates cleanly
        Path legacyDb = tempDir.resolve("legacy.db");
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + legacyDb);
             Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        username TEXT NOT NULL UNIQUE COLLATE NOCASE,
                        email TEXT NOT NULL UNIQUE COLLATE NOCASE,
                        password_hash TEXT NOT NULL,
                        full_name TEXT NOT NULL,
                        bio TEXT NOT NULL DEFAULT '',
                        avatar_path TEXT,
                        avatar_color TEXT NOT NULL DEFAULT '#4F46E5',
                        theme_preference TEXT NOT NULL DEFAULT 'LIGHT',
                        notifications_enabled INTEGER NOT NULL DEFAULT 1,
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL
                    )
                    """);
            stmt.execute("""
                    CREATE TABLE posts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER NOT NULL,
                        content TEXT NOT NULL CHECK(length(trim(content)) > 0 AND length(content) <= 280),
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL,
                        is_edited INTEGER NOT NULL DEFAULT 0,
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """);
        }
        ServiceContext migratedServices = new ServiceContext(new DatabaseManager(legacyDb));
        User legacyUser = migratedServices.getAuthService().register(
                "legacy_user", "legacy@test.com", "Legacy User", "Secret123", "Secret123");
        Post migratedPhotoPost = migratedServices.getPostService()
                .createPost(legacyUser.getId(), "", sourceImage.toString());
        assertNotNull(migratedPhotoPost.getImagePath());
    }

    @Test
    void demoSeederPopulatesRealisticPostsPhotosReelsAndIsIdempotent() {
        User demoUser = services.getDemoDataSeeder().loginOrSeedDemoAccount();
        assertEquals("alex_morgan", demoUser.getUsername());
        assertTrue(services.getSessionManager().isLoggedIn());

        List<Post> explore = services.getPostService().getExplorePosts(demoUser.getId(), 50, 0);
        assertTrue(explore.size() >= 6, "Demo workspace should contain multiple posts");
        assertTrue(explore.stream().anyMatch(p -> p.getMediaType() == Post.MediaType.IMAGE),
                "Demo workspace should contain photo posts");
        assertTrue(explore.stream().anyMatch(p -> p.getMediaType() == Post.MediaType.REEL),
                "Demo workspace should contain animated reel posts");
        assertTrue(services.getNotificationService().getUnreadCount(demoUser.getId()) > 0,
                "Demo user should start with unread notifications");
        assertFalse(services.getUserService().getSuggestedUsers(demoUser.getId(), 5).isEmpty(),
                "Demo user should have suggested users to follow");

        // Re-running demo login must not duplicate seeded posts/users
        services.getAuthService().logout();
        User secondLogin = services.getDemoDataSeeder().loginOrSeedDemoAccount();
        assertEquals(demoUser.getId(), secondLogin.getId());
        assertEquals(explore.size(), services.getPostService().getExplorePosts(demoUser.getId(), 50, 0).size());
    }
}
