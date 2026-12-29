package io.github.natswarchuan.core.annotation;

import io.github.natswarchuan.common.constant.RateLimitConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative rate-limiting annotation for Controller interfaces and methods.
 *
 * <p>Enforces fixed-window in-memory rate limiting per IP address, user, or tenant key using
 * monotonic {@code System.nanoTime()} buckets inside a bounded Caffeine cache (or a custom
 * {@code RateLimiterProvider} bean such as Redis when configured).
 *
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {

  /**
   * Maximum allowed requests within the time window.
   *
   * @return request capacity count
   */
  int requests() default RateLimitConstant.DEFAULT_REQUESTS_PER_WINDOW;

  /**
   * Time window length in seconds.
   *
   * @return window size in seconds
   */
  int windowSeconds() default RateLimitConstant.DEFAULT_WINDOW_SECONDS;

  /**
   * SpEL expression or partition key (e.g. {@code "IP"}, {@code "TENANT"}, or {@code "#userId"}).
   *
   * @return rate limit partition key
   */
  String partitionKey() default "IP";
}

