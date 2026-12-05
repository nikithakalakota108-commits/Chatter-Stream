package com.chatterstream.model;

/**
 * Represents a hashtag topic extracted from posts.
 */
public record TrendingTopic(String tag, int postCount) {
}
