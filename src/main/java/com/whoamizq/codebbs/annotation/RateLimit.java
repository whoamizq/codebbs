package com.whoamizq.codebbs.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Redis-backed sliding/fixed window rate limiter for sensitive HTTP endpoints.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

    /**
     * Logical bucket identifier (e.g. "login", "publish", "comment").
     */
    String key();

    /**
     * Maximum allowed requests within {@link #windowSeconds()}.
     */
    int maxRequests() default 20;

    /**
     * Rate-limit window duration in seconds.
     */
    int windowSeconds() default 60;

    /**
     * When true, partition by authenticated user id if logged in (falling back to client IP).
     */
    boolean perUser() default false;
}
