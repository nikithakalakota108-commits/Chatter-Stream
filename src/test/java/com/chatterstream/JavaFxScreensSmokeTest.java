package com.chatterstream;

import com.chatterstream.controller.NavigationManager;
import com.chatterstream.controller.Screen;
import com.chatterstream.database.DatabaseManager;
import com.chatterstream.model.User;
import com.chatterstream.service.ServiceContext;
import com.chatterstream.util.AsyncExecutor;
import javafx.application.Platform;
import javafx.stage.Stage;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that all 10 JavaFX FXML screens, CSS stylesheets, and controllers load without errors.
 */
class JavaFxScreensSmokeTest {
    private static boolean fxAvailable = false;

    @TempDir
    Path tempDir;

    @BeforeAll
    static void initJavaFx() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(() -> {
                fxAvailable = true;
                latch.countDown();
            });
            latch.await(10, TimeUnit.SECONDS);
        } catch (IllegalStateException alreadyStarted) {
            fxAvailable = true;
        } catch (Throwable headlessOrInitFailure) {
            fxAvailable = false;
        }
    }

    @Test
    void allTenScreensLoadAndNavigateCleanly() throws Exception {
        Assumptions.assumeTrue(fxAvailable, "JavaFX toolkit unavailable in headless environment");

        Path dbPath = tempDir.resolve("ui-smoke.db");
        ServiceContext services = new ServiceContext(new DatabaseManager(dbPath));
        User user = services.getDemoDataSeeder().loginOrSeedDemoAccount();

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();

        Platform.runLater(() -> {
            try {
                Stage stage = new Stage();
                NavigationManager nav = new NavigationManager(stage, services);

                nav.showLogin();
                assertNotNull(stage.getScene().getRoot());

                nav.showRegister();
                assertNotNull(stage.getScene().getRoot());

                nav.showMainApp();
                nav.navigateTo(Screen.HOME);
                nav.navigateTo(Screen.EXPLORE);
                nav.openProfile(user.getId());
                nav.openEditProfile();
                nav.openFollowers(user.getId());
                nav.openFollowing(user.getId());
                nav.navigateTo(Screen.NOTIFICATIONS);
                nav.navigateTo(Screen.SETTINGS);

                nav.applyTheme("DARK");
                assertEquals(2, stage.getScene().getStylesheets().size());
                nav.applyTheme("LIGHT");
                assertEquals(1, stage.getScene().getStylesheets().size());

                stage.close();
            } catch (Throwable t) {
                error.set(t);
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(15, TimeUnit.SECONDS), "JavaFX UI smoke test timed out");
        assertTrue(AsyncExecutor.awaitIdle(5000), "Background tasks did not finish before cleanup");
        if (error.get() != null) {
            fail("JavaFX screen loading failed", error.get());
        }
    }
}
