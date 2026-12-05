package com.chatterstream.service;

import com.chatterstream.dao.UserDao;
import com.chatterstream.model.Post;
import com.chatterstream.model.User;
import com.chatterstream.util.DemoMediaGenerator;

import java.awt.Color;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Seeds realistic sample accounts, posts, showcase images, animated reels,
 * follows, likes, comments, and notifications into SQLite for Demo Mode.
 */
public class DemoDataSeeder {
    public static final String DEMO_USERNAME = "alex_morgan";
    public static final String DEMO_PASSWORD = "Demo1234";

    private final UserDao userDao;
    private final AuthService authService;
    private final PostService postService;
    private final UserService userService;
    private final Path mediaDirectory;

    public DemoDataSeeder(UserDao userDao,
                          AuthService authService,
                          PostService postService,
                          UserService userService,
                          Path mediaDirectory) {
        this.userDao = userDao;
        this.authService = authService;
        this.postService = postService;
        this.userService = userService;
        this.mediaDirectory = mediaDirectory;
    }

    public User loginOrSeedDemoAccount() {
        if (!userDao.existsByUsername(DEMO_USERNAME)) {
            seedDemoWorkspace();
        }
        return authService.login(DEMO_USERNAME, DEMO_PASSWORD);
    }

    public void seedDemoWorkspace() {
        User alex = authService.register(
                DEMO_USERNAME, "alex.morgan@chatterstream.dev", "Alex Morgan", DEMO_PASSWORD, DEMO_PASSWORD);
        userService.updateProfile(
                alex.getId(),
                "Alex Morgan",
                "Product Engineer & UI Architect · Building #JavaFX desktop experiences & #LocalFirst apps.",
                null,
                "#4F46E5"
        );

        User priya = authService.register(
                "priya_nair", "priya.nair@chatterstream.dev", "Priya Nair", DEMO_PASSWORD, DEMO_PASSWORD);
        userService.updateProfile(
                priya.getId(),
                "Priya Nair",
                "Staff Systems Engineer · Distributed storage, #SQLite internals & clean #Java architecture.",
                null,
                "#0EA5E9"
        );

        User marcus = authService.register(
                "marcus_chen", "marcus.chen@chatterstream.dev", "Marcus Chen", DEMO_PASSWORD, DEMO_PASSWORD);
        userService.updateProfile(
                marcus.getId(),
                "Marcus Chen",
                "Design Lead · Crafting #DesignSystems, dark themes, and expressive motion.",
                null,
                "#EC4899"
        );

        User elena = authService.register(
                "elena_rostova", "elena.r@chatterstream.dev", "Elena Rostova", DEMO_PASSWORD, DEMO_PASSWORD);
        userService.updateProfile(
                elena.getId(),
                "Elena Rostova",
                "Data & AI Engineer · Turning streams into real-time community insights.",
                null,
                "#10B981"
        );

        User devPulse = authService.register(
                "dev_pulses", "hello@devpulse.dev", "DevPulse Studio", DEMO_PASSWORD, DEMO_PASSWORD);
        userService.updateProfile(
                devPulse.getId(),
                "DevPulse Studio",
                "Short engineering #Reels, product launches & weekly Java developer highlights.",
                null,
                "#8B5CF6"
        );

        // Generate real showcase photos & animated GIF reels on disk
        Path demoMediaDir = mediaDirectory.resolve("demo");
        String archPhotoPath = null;
        String uiPhotoPath = null;
        String motionReelPath = null;
        String pulseReelPath = null;

        try {
            archPhotoPath = DemoMediaGenerator.generateShowcaseImage(
                    demoMediaDir.resolve("demo_arch_showcase.png"),
                    "ChatterStream Architecture",
                    "Layered Controllers · Services · JDBC DAOs · SQLite",
                    "ARCHITECTURE",
                    new Color(30, 27, 75),
                    new Color(14, 165, 233)
            ).toString();

            uiPhotoPath = DemoMediaGenerator.generateShowcaseImage(
                    demoMediaDir.resolve("demo_ui_showcase.png"),
                    "Modern Desktop Social UI",
                    "Crisp SVG Icons · Light & Dark Themes · Media Feed",
                    "DESIGN SYSTEM",
                    new Color(15, 23, 42),
                    new Color(236, 72, 153)
            ).toString();

            motionReelPath = DemoMediaGenerator.generateAnimatedReel(
                    demoMediaDir.resolve("demo_motion_reel.gif"),
                    "60fps UI Motion Reel",
                    "Interactive desktop streams powered by JavaFX",
                    new Color(49, 46, 129),
                    new Color(14, 116, 144),
                    new Color(56, 189, 248)
            ).toString();

            pulseReelPath = DemoMediaGenerator.generateAnimatedReel(
                    demoMediaDir.resolve("demo_pulse_reel.gif"),
                    "Community Pulse Reel",
                    "Live #hashtag trends & analytics from SQLite",
                    new Color(88, 28, 135),
                    new Color(190, 24, 93),
                    new Color(244, 114, 182)
            ).toString();
        } catch (IOException ignored) {
            // Text posts still seed cleanly if graphics environment fails
        }

        // Follow graph: Alex follows Priya, Marcus, DevPulse (Elena stays in "Who to follow")
        userService.toggleFollow(alex.getId(), priya.getId());
        userService.toggleFollow(alex.getId(), marcus.getId());
        userService.toggleFollow(alex.getId(), devPulse.getId());

        userService.toggleFollow(priya.getId(), alex.getId());
        userService.toggleFollow(marcus.getId(), alex.getId());
        userService.toggleFollow(elena.getId(), alex.getId());
        userService.toggleFollow(devPulse.getId(), priya.getId());
        userService.toggleFollow(priya.getId(), marcus.getId());

        // Posts across Text, Photos, and Reels
        Post p1 = postService.createPost(
                priya.getId(),
                "Engineering note: local-first #SQLite with WAL mode and strict foreign keys gives desktop apps instant reads and rock-solid persistence. #Java #Architecture"
        );

        Post p2 = postService.createPost(
                alex.getId(),
                "Just wrapped up the 3-column desktop architecture for #ChatterStream! Clean separation between JavaFX controllers, services, and JDBC DAOs. #JavaFX #Java",
                archPhotoPath,
                Post.MediaType.IMAGE
        );

        Post p3 = postService.createPost(
                elena.getId(),
                "Watch how live #hashtags and community metrics update straight from SQLite! #Reels #DataEngineering #LocalFirst",
                pulseReelPath,
                Post.MediaType.REEL
        );

        Post p4 = postService.createPost(
                marcus.getId(),
                "Polished the new Light & Dark card surfaces today—soft shadows, rounded media previews, and crisp vector icons. What do you think? #DesignSystems #UIUX",
                uiPhotoPath,
                Post.MediaType.IMAGE
        );

        Post p5 = postService.createPost(
                devPulse.getId(),
                "Weekend Reel: Building fluid desktop micro-interactions and animated media feeds in pure #JavaFX! #Reels #BuildInPublic",
                motionReelPath,
                Post.MediaType.REEL
        );

        Post p6 = postService.createPost(
                marcus.getId(),
                "Reminder for every developer: ship something small today, test edge cases early, and keep your code readable. #CleanCode #BuildInPublic"
        );

        // Realistic likes & comments (including notifications for Alex)
        postService.toggleLike(p2.getId(), priya.getId());
        postService.toggleLike(p2.getId(), marcus.getId());
        postService.toggleLike(p2.getId(), elena.getId());
        postService.addComment(p2.getId(), priya.getId(), "Super clean layering! Foreign key enforcement in SQLite is a great touch.");
        postService.addComment(p2.getId(), marcus.getId(), "The centered feed column feels so much cleaner on wide screens.");

        postService.toggleLike(p4.getId(), alex.getId());
        postService.toggleLike(p4.getId(), priya.getId());
        postService.addComment(p4.getId(), alex.getId(), "Love the contrast in dark mode!");

        postService.toggleLike(p5.getId(), alex.getId());
        postService.toggleLike(p5.getId(), elena.getId());
        postService.addComment(p5.getId(), priya.getId(), "Smooth playback right inside the feed card!");

        postService.toggleLike(p3.getId(), marcus.getId());
        postService.toggleLike(p1.getId(), alex.getId());
        postService.toggleLike(p6.getId(), alex.getId());
    }
}
