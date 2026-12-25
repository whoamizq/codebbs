package com.whoamizq.codebbs.interceptor;

import com.whoamizq.codebbs.annotation.RateLimit;
import com.whoamizq.codebbs.exception.CustomizeErrorCode;
import com.whoamizq.codebbs.exception.CustomizeException;
import com.whoamizq.codebbs.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;

/**
 * Enforces {@link RateLimit} annotations using Redis atomic INCR + EXPIRE.
 * Fails open gracefully if Redis is temporarily unavailable.
 */
@Component
@Slf4j
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final String KEY_PREFIX = "cb:rl:";

    private final StringRedisTemplate redisTemplate;

    public RateLimitInterceptor(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        RateLimit rateLimit = handlerMethod.getMethodAnnotation(RateLimit.class);
        if (rateLimit == null) {
            return true;
        }

        String subject = resolveSubject(request, rateLimit.perUser());
        String redisKey = KEY_PREFIX + rateLimit.key() + ":" + subject;

        Long currentCount;
        try {
            currentCount = redisTemplate.opsForValue().increment(redisKey);
            if (currentCount != null && currentCount == 1L) {
                redisTemplate.expire(redisKey, Duration.ofSeconds(rateLimit.windowSeconds()));
            }
        } catch (Exception e) {
            log.warn("Redis unavailable during rate-limit check for key {}, failing open: {}", redisKey, e.getMessage());
            return true;
        }

        if (currentCount != null && currentCount > rateLimit.maxRequests()) {
            log.warn("Rate limit exceeded for {} (count={}, limit={}/{}s)",
                    redisKey, currentCount, rateLimit.maxRequests(), rateLimit.windowSeconds());
            throw new CustomizeException(CustomizeErrorCode.TOO_MANY_REQUESTS);
        }
        return true;
    }

    private String resolveSubject(HttpServletRequest request, boolean perUser) {
        if (perUser) {
            HttpSession session = request.getSession(false);
            if (session != null && session.getAttribute("user") instanceof User user && user.getId() != null) {
                return "u:" + user.getId();
            }
        }
        return "ip:" + resolveClientIp(request);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.isNotBlank(forwarded)) {
            String first = forwarded.split(",")[0].trim();
            if (StringUtils.isNotBlank(first)) {
                return first;
            }
        }
        String realIp = request.getHeader("X-Real-IP");
        if (StringUtils.isNotBlank(realIp)) {
            return realIp.trim();
        }
        String remoteAddr = request.getRemoteAddr();
        return StringUtils.isNotBlank(remoteAddr) ? remoteAddr : "unknown";
    }
}
