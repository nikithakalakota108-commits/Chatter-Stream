package com.chatterstream.service;

import com.chatterstream.dao.CommentDao;
import com.chatterstream.dao.FollowDao;
import com.chatterstream.dao.LikeDao;
import com.chatterstream.dao.NotificationDao;
import com.chatterstream.dao.PostDao;
import com.chatterstream.dao.UserDao;
import com.chatterstream.database.DatabaseManager;

import java.nio.file.Path;

/**
 * Central application service container wiring DAOs, services, and session state.
 */
public class ServiceContext {
    private final DatabaseManager databaseManager;
    private final SessionManager sessionManager;
    private final AuthService authService;
    private final PostService postService;
    private final UserService userService;
    private final NotificationService notificationService;
    private final DemoDataSeeder demoDataSeeder;

    public ServiceContext(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
        this.sessionManager = new SessionManager();

        UserDao userDao = new UserDao(databaseManager);
        PostDao postDao = new PostDao(databaseManager);
        LikeDao likeDao = new LikeDao(databaseManager);
        CommentDao commentDao = new CommentDao(databaseManager);
        FollowDao followDao = new FollowDao(databaseManager);
        NotificationDao notificationDao = new NotificationDao(databaseManager);

        Path mediaDir = databaseManager.getDatabasePath().getParent().resolve("media");

        this.authService = new AuthService(userDao, sessionManager);
        this.postService = new PostService(postDao, likeDao, commentDao, userDao, notificationDao, mediaDir);
        this.userService = new UserService(userDao, followDao, notificationDao, sessionManager);
        this.notificationService = new NotificationService(notificationDao);
        this.demoDataSeeder = new DemoDataSeeder(userDao, authService, postService, userService, mediaDir);
    }

    public static ServiceContext createDefault() {
        return new ServiceContext(DatabaseManager.getInstance());
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public PostService getPostService() {
        return postService;
    }

    public UserService getUserService() {
        return userService;
    }

    public NotificationService getNotificationService() {
        return notificationService;
    }

    public DemoDataSeeder getDemoDataSeeder() {
        return demoDataSeeder;
    }
}
