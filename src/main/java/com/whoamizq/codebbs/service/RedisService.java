package com.whoamizq.codebbs.service;

import java.util.Map;

/**
 * Redis-backed comment like service.
 */
public interface RedisService {

    /**
     * Toggle like state for a comment by a given user.
     *
     * @return true if now liked, false if now unliked
     */
    boolean toggleLike(Long commentId, Long userId);

    /**
     * Check whether user has liked a comment.
     */
    boolean isLiked(Long commentId, Long userId);

    /**
     * Get current like count for a comment (falls back to DB value if not yet in Redis).
     */
    long getLikedCount(Long commentId, long dbFallbackCount);

    /**
     * Snapshot all comment like counts currently stored in Redis for periodic MySQL sync.
     */
    Map<Long, Long> snapshotAllLikedCounts();
}
