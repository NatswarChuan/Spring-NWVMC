package io.github.natswarchuan.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants eliminating magic strings and numeric literals across Release 0.1.3 security,
 * idempotency claim fencing, WebSocket auto-bridge, and proxy guard rollback unit tests.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-14
 */
public final class Release013TestConstant {

  private Release013TestConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Method name invoked on sample protected proxy controller interface. */
  public static final String METHOD_EXECUTE_MUTATION = "executeProtectedMutation";

  /** Client idempotency key used when circuit breaker is open. */
  public static final String KEY_CB_OPEN = "cb-open-key-013";

  /** Client idempotency key used when circuit breaker is half-open. */
  public static final String KEY_CB_HALF_OPEN = "cb-half-open-key-013";

  /** Scoped in-flight key used in AOP claim-fencing unit test. */
  public static final String KEY_FENCE_AOP = "FenceOp:k-013";

  /** Stale token string guaranteed distinct from newly minted UUIDv7 claim tokens. */
  public static final String TOKEN_STALE = "00000000-0000-7000-8000-000000000001";

  /** Scoped key string passed to minimal 3-method SPI provider test. */
  public static final String KEY_SPI_MINIMAL = "SpiMinimal:order-013";

  /** Completed status payload marker in null-expiresAt fencing check. */
  public static final String HASH_TEST = "sha256-hash-013";

  /** Sample failure error message simulating downstream outage to open breaker. */
  public static final String ERR_DOWNSTREAM = "downstream-outage-013";

  /** Allowed origin pattern string used when verifying configurable REST CORS. */
  public static final String ORIGIN_CONSOLE = "https://console.novamart.example";

  /** Disallowed third-party origin verified rejected by configured CORS policy. */
  public static final String ORIGIN_UNTRUSTED = "https://evil.example";

  /** Simulated WebSocket handshake request path. */
  public static final String PATH_WS_CONNECT = "/ws-connect";

  /** Configured test TTL seconds for fencing tests. */
  public static final long TTL_60_SECONDS = 60L;

  /** Sample duration in nanoseconds recorded to trip circuit breaker failure threshold. */
  public static final long DURATION_NANOS = 1_000_000L;

  /** Strict-Transport-Security 1-year max-age directive verified in HSTS response headers. */
  public static final String HSTS_MAX_AGE_DIRECTIVE = "max-age=31536000";

  /** Strict-Transport-Security includeSubDomains directive verified in HSTS response headers. */
  public static final String HSTS_INCLUDE_SUBDOMAINS = "includeSubDomains";
}
