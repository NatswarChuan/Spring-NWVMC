package io.github.natswarchuan.module.metrics.constant;

/**
 * Constants supporting Stage 4 observability unit tests without hard-coded literals.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class DynamicEntityMetricsTestConstant {

  /** Sample entity identifier used for proxy duration timer assertions. */
  public static final String ENTITY_PRODUCT = "Product";

  /** Sample CRUD operation label used for timer tag assertions. */
  public static final String OPERATION_FIND = "findAll";

  /** Sample duration measurement in nanoseconds. */
  public static final long SAMPLE_DURATION_NANOS = 1_500_000L;

  /** Sample pending transactional outbox count for gauge initialization tests. */
  public static final int PENDING_OUTBOX_INITIAL = 4;

  /** Expected incremented pending outbox count after enqueue signal. */
  public static final double EXPECTED_PENDING_INCREMENTED = 5.0D;

  /** Expected count for single metric observation assertions. */
  public static final double EXPECTED_SINGLE_COUNT = 1.0D;

  /** Expected count for single timer event assertions. */
  public static final long EXPECTED_SINGLE_LONG_COUNT = 1L;

  /** Expected count after recording two default-partition events. */
  public static final double EXPECTED_TWO_COUNT = 2.0D;

  /** Cache TTL in seconds used during HTTP ETag helper verification. */
  public static final int CACHE_MAX_AGE_SECONDS = 60;

  /** Whitespace partition label used to exercise blank-label fallback. */
  public static final String BLANK_PARTITION_INPUT = "   ";

  /** Circuit breaker name used during Micrometer gauge verification. */
  public static final String CIRCUIT_BREAKER_NAME = "orders-service";

  /** Sample method name declared on {@code SampleRateLimitedMetricsController}. */
  public static final String METHOD_FETCH = "fetch";

  /** Rate limit partition policy under test. */
  public static final String PARTITION_IP = "IP";

  /** Sample client rejection message used by rate limit exception stubs. */
  public static final String MSG_QUOTA_EXCEEDED = "quota exceeded";

  /** Sample request quota for rate limiter test stubbing. */
  public static final int RATE_LIMIT_QUOTA = 5;

  /** Sample sliding window duration in seconds for rate limiter test stubbing. */
  public static final int RATE_LIMIT_WINDOW_SECONDS = 60;

  /** Sample payload string evaluated by {@code HttpCacheEvaluatorHelper}. */
  public static final String SAMPLE_CACHE_PAYLOAD = "cached-catalog-payload";

  /** Sample HTTP request path bound into mock servlet requests. */
  public static final String SAMPLE_REQUEST_URI = "/api/v1/products";

  private DynamicEntityMetricsTestConstant() {
    // Utility constant class
  }
}
