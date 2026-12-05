package com.chatterstream;

/**
 * Non-Application launcher helper for IDEs that invoke main directly from the classpath.
 */
public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        Main.main(args);
    }
}
