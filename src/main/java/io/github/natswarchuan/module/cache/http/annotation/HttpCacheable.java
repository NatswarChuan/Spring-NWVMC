package io.github.natswarchuan.module.cache.http.annotation;

import io.github.natswarchuan.module.cache.http.constant.HttpCacheConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative annotation enabling HTTP conditional requests and RFC 7232 ETag caching on endpoints.
 *
 * <p>When placed on an AutoApiController interface or method:
 * <ul>
 *   <li>Computes a weak ETag based on response content.</li>
 *   <li>Evaluates the client's {@code If-None-Match} header.</li>
 *   <li>Returns {@code 304 Not Modified} with 0 bytes body on cache hits.</li>
 *   <li>Appends {@code ETag} and {@code Cache-Control} headers on fresh responses.</li>
 * </ul>
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Documented
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface HttpCacheable {

  /**
   * Cache-Control max-age duration in seconds.
   *
   * @return duration in seconds
   */
  int maxAgeSeconds() default HttpCacheConstant.DEFAULT_MAX_AGE_SECONDS;

  /**
   * Whether the cache is private (only cacheable by client browser, not shared CDNs).
   *
   * <p>Defaults to {@code true} to prevent cross-tenant or authenticated response leakage in shared
   * proxies; set to {@code false} explicitly only for anonymous public resources.
   *
   * @return true for private cache
   */
  boolean isPrivate() default true;

  /**
   * Whether to append the {@code must-revalidate} directive.
   *
   * @return true to require revalidation
   */
  boolean mustRevalidate() default true;

  /**
   * Whether to generate and validate entity tags (ETags).
   *
   * @return true to enable ETags
   */
  boolean generateETag() default true;
}

