package com.chatterstream.util;

import com.chatterstream.exception.ValidationException;
import com.chatterstream.model.Post;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/**
 * Persists user-selected post images, reels, and videos inside the application data directory.
 */
public final class MediaStorageUtil {
    private static final long MAX_MEDIA_BYTES = 50L * 1024L * 1024L;
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "gif", "webp");
    private static final Set<String> VIDEO_EXTENSIONS = Set.of("mp4", "m4v");

    private MediaStorageUtil() {
    }

    public static String storePostMedia(String sourcePath, Path mediaDirectory) {
        if (sourcePath == null || sourcePath.trim().isEmpty()) {
            return null;
        }
        Path source = Paths.get(sourcePath.trim());
        if (!Files.exists(source) || !Files.isRegularFile(source)) {
            throw new ValidationException("Selected media file does not exist.");
        }

        if (mediaDirectory != null && source.toAbsolutePath().startsWith(mediaDirectory.toAbsolutePath())) {
            return source.toAbsolutePath().toString();
        }

        String fileName = source.getFileName().toString();
        String extension = extractExtension(fileName);
        if (!IMAGE_EXTENSIONS.contains(extension) && !VIDEO_EXTENSIONS.contains(extension)) {
            throw new ValidationException("Unsupported media format. Please choose PNG, JPG, GIF, WEBP, or MP4.");
        }

        try {
            if (Files.size(source) > MAX_MEDIA_BYTES) {
                throw new ValidationException("Media size must be 50 MB or smaller.");
            }
            Files.createDirectories(mediaDirectory);
            Path target = mediaDirectory.resolve("post_" + UUID.randomUUID() + "." + extension);
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            return target.toAbsolutePath().toString();
        } catch (IOException e) {
            throw new ValidationException("Failed to save media attachment: " + e.getMessage());
        }
    }

    public static Post.MediaType resolveMediaType(String path, Post.MediaType requestedType) {
        if (path == null || path.isBlank()) {
            return Post.MediaType.NONE;
        }
        String ext = extractExtension(path);
        if (VIDEO_EXTENSIONS.contains(ext)) {
            return Post.MediaType.VIDEO;
        }
        if (requestedType == Post.MediaType.REEL) {
            return Post.MediaType.REEL;
        }
        return Post.MediaType.IMAGE;
    }

    private static String extractExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase();
    }
}
