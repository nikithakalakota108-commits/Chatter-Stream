package com.chatterstream.util;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Formats Instant timestamps for feeds, comments, and notifications.
 */
public final class TimeFormatter {
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("MMM d, yyyy")
            .withZone(ZoneId.systemDefault());
    private static final DateTimeFormatter FULL_DATE_TIME = DateTimeFormatter.ofPattern("MMM d, yyyy 'at' hh:mm a")
            .withZone(ZoneId.systemDefault());

    private TimeFormatter() {
    }

    public static String formatRelative(Instant timestamp) {
        if (timestamp == null) {
            return "";
        }
        Duration duration = Duration.between(timestamp, Instant.now());
        long seconds = Math.max(0, duration.getSeconds());
        if (seconds < 45) {
            return "Just now";
        }
        long minutes = seconds / 60;
        if (minutes < 60) {
            return minutes + "m";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + "h";
        }
        long days = hours / 24;
        if (days < 7) {
            return days + "d";
        }
        return SHORT_DATE.format(timestamp);
    }

    public static String formatFull(Instant timestamp) {
        if (timestamp == null) {
            return "";
        }
        return FULL_DATE_TIME.format(timestamp);
    }
}
