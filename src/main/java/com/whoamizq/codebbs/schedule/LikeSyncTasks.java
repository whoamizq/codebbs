package com.whoamizq.codebbs.schedule;

import com.whoamizq.codebbs.mapper.CommentExtMapper;
import com.whoamizq.codebbs.service.RedisService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Periodically persists Redis comment like counts to MySQL so counts survive Redis restarts.
 */
@Component
@Slf4j
public class LikeSyncTasks {

    private final RedisService redisService;
    private final CommentExtMapper commentExtMapper;

    public LikeSyncTasks(RedisService redisService, CommentExtMapper commentExtMapper) {
        this.redisService = redisService;
        this.commentExtMapper = commentExtMapper;
    }

    @Scheduled(fixedDelay = 1000 * 60 * 10)
    public void syncLikesToDatabase() {
        Map<Long, Long> counts = redisService.snapshotAllLikedCounts();
        if (counts.isEmpty()) {
            return;
        }
        int synced = 0;
        for (Map.Entry<Long, Long> entry : counts.entrySet()) {
            commentExtMapper.updateLikeCount(entry.getKey(), entry.getValue());
            synced++;
        }
        log.debug("Synced {} comment like counts from Redis to MySQL", synced);
    }
}
