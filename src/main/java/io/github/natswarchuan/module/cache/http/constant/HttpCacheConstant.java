package io.github.natswarchuan.module.cache.http.constant;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.HexFormat;

/**
 * Constants defining HTTP cache headers, directives, algorithms, and diagnostic logs.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class HttpCacheConstant {

  private HttpCacheConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Default HTTP cache max-age duration in seconds. */
  public static final int DEFAULT_MAX_AGE_SECONDS = 60;

  /** Standard HTTP request header for conditional validation. */
  public static final String HEADER_IF_NONE_MATCH = "If-None-Match";

  /** Standard HTTP response header containing entity tag. */
  public static final String HEADER_ETAG = "ETag";

  /** Standard HTTP response header containing caching directives. */
  public static final String HEADER_CACHE_CONTROL = "Cache-Control";

  /** Standard HTTP response header instructing shared caches which request headers vary output. */
  public static final String HEADER_VARY = "Vary";

  /** Standard HTTP request header conveying preferred client language tag. */
  public static final String HEADER_ACCEPT_LANGUAGE = "Accept-Language";

  /** Vary header value isolating responses per caller credentials, locale, and tenant header. */
  public static final String VALUE_VARY_AUTH_TENANT =
      "Authorization, Accept-Language, X-Tenant-ID";

  /** Weak ETag prefix per RFC 7232. */
  public static final String PREFIX_WEAK_ETAG = "W/\"";

  /** ETag enclosing suffix quotation mark. */
  public static final String SUFFIX_ETAG = "\"";

  /** Cache-Control public directive prefix. */
  public static final String DIRECTIVE_PUBLIC = "public, max-age=";

  /** Cache-Control private directive prefix. */
  public static final String DIRECTIVE_PRIVATE = "private, max-age=";

  /** Cache-Control must-revalidate suffix directive. */
  public static final String DIRECTIVE_MUST_REVALIDATE = ", must-revalidate";

  /** Hash algorithm used to compute payload entity tag. */
  public static final String HASH_ALGORITHM = "SHA-256";

  /** Log template when HTTP 304 Not Modified condition is satisfied. */
  public static final String LOG_CACHE_HIT = "HTTP 304 Not Modified returned for ETag: {} on URI: {}";

  /** Log template when attaching fresh ETag and Cache-Control headers. */
  public static final String LOG_CACHE_ATTACHED = "Attached ETag: {} and Cache-Control: {} on URI: {}";

  /** Log template when entity tag computation finishes. */
  public static final String LOG_HASH_COMPUTED = "Computed ETag hash: {} for payload of type: {}";

  /** Pre-allocated immutable hex formatter avoiding per-response allocations during ETag hashing. */
  public static final HexFormat HEX_FORMATTER = HexFormat.of();

  /** Reflective method name for {@code HttpHeaders#getFirst(String)}. */
  public static final String METHOD_GET_FIRST = "getFirst";
}

