package com.whoamizq.codebbs.service.impl;

import com.whoamizq.codebbs.enums.LikedStatusEnum;
import com.whoamizq.codebbs.service.RedisService;
import com.whoamizq.codebbs.utils.RedisKeyUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Redis-backed comment like implementation using safe String hashes and proper Cursor cleanup.
 */
@Service
@Slf4j
public class RedisServiceImpl implements RedisService {

    private final StringRedisTemplate redisTemplate;

    public RedisServiceImpl(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean toggleLike(Long commentId, Long userId) {
        String key = RedisKeyUtil.getLikedKey(String.valueOf(commentId), String.valueOf(userId));
        String commentKey = String.valueOf(commentId);
        Object existing = redisTemplate.opsForHash().get(RedisKeyUtil.MAP_KEY_USER_LIKED, key);
        boolean currentlyLiked = String.valueOf(LikedStatusEnum.LIKE.getCode()).equals(existing);

        if (currentlyLiked) {
            redisTemplate.opsForHash().put(
                    RedisKeyUtil.MAP_KEY_USER_LIKED, key, String.valueOf(LikedStatusEnum.UNLIKE.getCode()));
            Long nextCount = redisTemplate.opsForHash().increment(RedisKeyUtil.MAP_KEY_USER_LIKED_COUNT, commentKey, -1L);
            if (nextCount != null && nextCount < 0) {
                redisTemplate.opsForHash().put(RedisKeyUtil.MAP_KEY_USER_LIKED_COUNT, commentKey, "0");
            }
            return false;
        } else {
            redisTemplate.opsForHash().put(
                    RedisKeyUtil.MAP_KEY_USER_LIKED, key, String.valueOf(LikedStatusEnum.LIKE.getCode()));
            redisTemplate.opsForHash().increment(RedisKeyUtil.MAP_KEY_USER_LIKED_COUNT, commentKey, 1L);
            return true;
        }
    }

    @Override
    public boolean isLiked(Long commentId, Long userId) {
        if (commentId == null || userId == null) {
            return false;
        }
        String key = RedisKeyUtil.getLikedKey(String.valueOf(commentId), String.valueOf(userId));
        Object value = redisTemplate.opsForHash().get(RedisKeyUtil.MAP_KEY_USER_LIKED, key);
        return String.valueOf(LikedStatusEnum.LIKE.getCode()).equals(value);
    }

    @Override
    public long getLikedCount(Long commentId, long dbFallbackCount) {
        if (commentId == null) {
            return 0L;
        }
        Object raw = redisTemplate.opsForHash().get(RedisKeyUtil.MAP_KEY_USER_LIKED_COUNT, String.valueOf(commentId));
        if (raw == null) {
            return Math.max(0L, dbFallbackCount);
        }
        try {
            return Math.max(0L, Long.parseLong(raw.toString()));
        } catch (NumberFormatException e) {
            return Math.max(0L, dbFallbackCount);
        }
    }

    @Override
    public Map<Long, Long> snapshotAllLikedCounts() {
        Map<Long, Long> result = new HashMap<>();
        try (Cursor<Map.Entry<Object, Object>> cursor = redisTemplate.opsForHash()
                .scan(RedisKeyUtil.MAP_KEY_USER_LIKED_COUNT, ScanOptions.NONE)) {
            while (cursor.hasNext()) {
                Map.Entry<Object, Object> entry = cursor.next();
                try {
                    Long commentId = Long.parseLong(entry.getKey().toString());
                    Long count = Math.max(0L, Long.parseLong(entry.getValue().toString()));
                    result.put(commentId, count);
                } catch (NumberFormatException ignored) {
                    log.debug("Skipping non-numeric Redis like count entry: {}", entry.getKey());
                }
            }
        } catch (Exception e) {
            log.warn("Failed to scan Redis like counts", e);
        }
        return result;
    }
}
