package com.chatterstream.util;

import javafx.application.Platform;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Executes database and service tasks off the JavaFX Application Thread.
 */
public final class AsyncExecutor {
    private static final AtomicInteger IN_FLIGHT = new AtomicInteger(0);
    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(4, runnable -> {
        Thread thread = new Thread(runnable, "chatterstream-worker");
        thread.setDaemon(true);
        return thread;
    });

    private AsyncExecutor() {
    }

    public static <T> void runAsync(Callable<T> task, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        IN_FLIGHT.incrementAndGet();
        EXECUTOR.submit(() -> {
            try {
                T result = task.call();
                if (onSuccess != null) {
                    Platform.runLater(() -> {
                        try {
                            onSuccess.accept(result);
                        } finally {
                            IN_FLIGHT.decrementAndGet();
                        }
                    });
                } else {
                    IN_FLIGHT.decrementAndGet();
                }
            } catch (Throwable ex) {
                if (onError != null) {
                    Platform.runLater(() -> {
                        try {
                            onError.accept(ex);
                        } finally {
                            IN_FLIGHT.decrementAndGet();
                        }
                    });
                } else {
                    IN_FLIGHT.decrementAndGet();
                }
            }
        });
    }

    public static void runAsync(Runnable task, Runnable onSuccess, Consumer<Throwable> onError) {
        runAsync(() -> {
            task.run();
            return null;
        }, ignored -> {
            if (onSuccess != null) {
                onSuccess.run();
            }
        }, onError);
    }

    public static boolean awaitIdle(long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (IN_FLIGHT.get() > 0 && System.currentTimeMillis() < deadline) {
            Thread.sleep(25);
        }
        return IN_FLIGHT.get() == 0;
    }

    public static void shutdown() {
        EXECUTOR.shutdownNow();
    }
}
