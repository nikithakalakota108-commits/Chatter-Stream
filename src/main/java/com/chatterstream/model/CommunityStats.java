package com.chatterstream.model;

/**
 * Live community statistics aggregated from SQLite.
 */
public record CommunityStats(int totalUsers, int totalPosts, int totalLikes, int totalComments) {
}
