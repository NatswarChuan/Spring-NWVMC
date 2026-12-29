package io.github.natswarchuan.config.properties;

import io.github.natswarchuan.common.constant.SecurityConstant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * Pure Java configuration properties governing servlet-level HTTP rate limiting.
 *
 * <p>Nested under {@code app.framework.security.rate-limit} with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@Getter
@Setter
public class RateLimitPolicyProperties {

  /** Master toggle enabling servlet-layer HTTP rate limiting (default: {@code true}). */
  private boolean enabled = true;

  /** Maximum allowed general requests per second per partition key (default: {@code 1000}). */
  private int generalPerSecond = SecurityConstant.DEFAULT_RATE_LIMIT_PER_SECOND;

  /** Maximum allowed authentication requests per second per client IP (default: {@code 20}). */
  private int authPerSecond = SecurityConstant.RATE_LIMIT_AUTH_PER_SECOND;

  /** Maximum bounded counter entries held in the L1 rate-limit cache (default: {@code 10000}). */
  private long cacheMaxSize = SecurityConstant.RATE_LIMIT_CACHE_MAX_SIZE;

  /** Path prefixes subjected to the stricter authentication rate-limit bucket. */
  private List<String> authPathPrefixes =
      new ArrayList<>(SecurityConstant.DEFAULT_RATE_LIMIT_AUTH_PREFIXES);

  /** Path patterns exempted from servlet rate limiting (health checks, OpenAPI, Dev Studio). */
  private List<String> excludedPaths =
      new ArrayList<>(SecurityConstant.DEFAULT_RATE_LIMIT_EXCLUDED_PATHS);

  /** Dedicated per-second cap for signed local storage downloads per client IP. */
  private int signedDownloadPerSecond = SecurityConstant.DEFAULT_SIGNED_DOWNLOAD_RATE_LIMIT;

  /** Enables opt-in Redis-backed distributed limiting for auth and signed-download paths. */
  private boolean distributed = false;
}
