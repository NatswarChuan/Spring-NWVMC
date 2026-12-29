package io.github.natswarchuan.module.metrics.constant;

/**
 * Constant identifiers for Micrometer metrics and Actuator health indicators.
 *
 * @author NatswarChuan
 */
public final class MetricConstant {

  /**
   * Metric name counting total dynamic entity CRUD requests.
   */
  public static final String METRIC_REQUESTS_TOTAL = "dynamic.entity.requests.total";

  /**
   * Metric name measuring execution latency of dynamic entity CRUD requests in seconds.
   */
  public static final String METRIC_DURATION_SECONDS = "dynamic.entity.duration.seconds";

  /**
   * Metric tag identifier for the target entity name.
   */
  public static final String TAG_ENTITY = "entity";

  /**
   * Metric tag identifier for the operation type.
   */
  public static final String TAG_OPERATION = "operation";

  /**
   * Metric tag identifier for the execution status.
   */
  public static final String TAG_STATUS = "status";

  /**
   * Metric tag value for successful execution.
   */
  public static final String STATUS_SUCCESS = "SUCCESS";

  /**
   * Metric tag value for failed execution.
   */
  public static final String STATUS_FAILED = "FAILED";

  /**
   * Health metadata key for total registered entities in Actuator health reports.
   */
  public static final String HEALTH_KEY_TOTAL_REGISTERED = "totalRegistered";

  /**
   * Health metadata key for registered entity names in Actuator health reports.
   */
  public static final String HEALTH_KEY_ENTITIES = "entities";

  /**
   * Metric tracking transactional outbox events dispatched total count.
   */
  public static final String METRIC_OUTBOX_DISPATCHED_TOTAL = "framework.outbox.dispatched.total";

  /**
   * Metric tracking current active SSE streaming connections count.
   */
  public static final String METRIC_REALTIME_ACTIVE_CONNECTIONS = "framework.realtime.active.connections";

  /**
   * Metric tracking datasource routing requests per target key.
   */
  public static final String METRIC_DATASOURCE_ROUTING_TOTAL = "framework.datasource.routing.total";

  /**
   * Tag identifier for target datasource key.
   */
  public static final String TAG_DATASOURCE = "datasource";

  /**
   * Metric description for total request count.
   */
  public static final String DESCRIPTION_REQUESTS = "Total count of dynamic entity CRUD operations";

  /**
   * Metric description for request execution latency.
   */
  public static final String DESCRIPTION_DURATION = "Execution latency of dynamic entity CRUD operations";

  /**
   * Stage 4 standardized timer tracking dynamic proxy controller request duration.
   */
  public static final String METRIC_PROXY_REQUEST_DURATION = "nwvmc.proxy.request.duration";

  /**
   * Description for {@link #METRIC_PROXY_REQUEST_DURATION}.
   */
  public static final String DESCRIPTION_PROXY_DURATION =
      "Latency of dynamic proxy controller request execution";

  /**
   * Stage 4 counter tracking HTTP cache evaluation outcomes (HIT / MISS).
   */
  public static final String METRIC_CACHE_HTTP_REQUESTS = "nwvmc.cache.http.requests";

  /**
   * Description for {@link #METRIC_CACHE_HTTP_REQUESTS}.
   */
  public static final String DESCRIPTION_CACHE_HTTP_REQUESTS =
      "Total HTTP conditional cache evaluations tagged by HIT or MISS outcome";

  /**
   * Metric tag key identifying HTTP cache outcome.
   */
  public static final String TAG_OUTCOME = "outcome";

  /**
   * Tag value recorded on HTTP 304 ETag cache hit.
   */
  public static final String OUTCOME_HIT = "HIT";

  /**
   * Tag value recorded on HTTP cache miss requiring full response emission.
   */
  public static final String OUTCOME_MISS = "MISS";

  /**
   * Stage 4 gauge tracking pending transactional outbox event count.
   */
  public static final String METRIC_OUTBOX_PENDING_EVENTS = "nwvmc.outbox.pending.events";

  /**
   * Description for {@link #METRIC_OUTBOX_PENDING_EVENTS}.
   */
  public static final String DESCRIPTION_OUTBOX_PENDING =
      "Current number of pending transactional outbox events";

  /**
   * Stage 4 timer tracking transactional outbox batch dispatch latency.
   */
  public static final String METRIC_OUTBOX_DISPATCH_DURATION = "nwvmc.outbox.dispatch.duration";

  /**
   * Description for {@link #METRIC_OUTBOX_DISPATCH_DURATION}.
   */
  public static final String DESCRIPTION_OUTBOX_DISPATCH =
      "Execution duration of transactional outbox event dispatch cycles";

  /**
   * Stage 4 gauge tracking Resilience4j circuit breaker state codes per circuit name.
   */
  public static final String METRIC_CIRCUIT_BREAKER_STATE =
      "nwvmc.resilience.circuitbreaker.state";

  /**
   * Description for {@link #METRIC_CIRCUIT_BREAKER_STATE}.
   */
  public static final String DESCRIPTION_CIRCUIT_BREAKER_STATE =
      "Resilience4j circuit breaker state code (0=CLOSED, 1=HALF_OPEN, 2=OPEN)";

  /**
   * Metric tag key identifying a named circuit breaker instance.
   */
  public static final String TAG_CIRCUIT_BREAKER = "circuit";

  /**
   * Stage 4 counter tracking rate limit rejections (HTTP 429).
   */
  public static final String METRIC_RATELIMIT_REJECTED_TOTAL = "nwvmc.ratelimit.rejected.total";

  /**
   * Description for {@link #METRIC_RATELIMIT_REJECTED_TOTAL}.
   */
  public static final String DESCRIPTION_RATELIMIT_REJECTED =
      "Total requests rejected by sliding-window rate limiter quotas";

  /**
   * Metric tag key identifying rate limit partition dimension.
   */
  public static final String TAG_PARTITION = "partition";

  /**
   * Fallback tag value when rate limit partition key is null or blank.
   */
  public static final String PARTITION_DEFAULT = "default";

  /** Numeric gauge code indicating CLOSED circuit breaker state. */
  public static final int CB_STATE_CLOSED = 0;

  /** Numeric gauge code indicating HALF_OPEN circuit breaker state. */
  public static final int CB_STATE_HALF_OPEN = 1;

  /** Numeric gauge code indicating OPEN / FORCED_OPEN / DISABLED circuit breaker state. */
  public static final int CB_STATE_OPEN = 2;

  /** Metric description for active real-time SSE and WebSocket streaming connections gauge. */
  public static final String DESCRIPTION_REALTIME_ACTIVE_CONNECTIONS =
      "Current number of active real-time SSE and WebSocket connections";

  /** Lightweight SQL liveness ping query executed by {@code DynamicEntityHealthIndicatorHelper}. */
  public static final String QUERY_HEALTH_PING = "SELECT 1";

  /** Regex matching UUID strings or purely numeric path segments for tag normalization. */
  public static final String REGEX_DYNAMIC_TAG_SEGMENT =
      "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}|\\b\\d{3,}\\b";

  /** Compiled pattern replacing dynamic ID segments in Micrometer tag values. */
  public static final java.util.regex.Pattern PATTERN_DYNAMIC_TAG_SEGMENT =
      java.util.regex.Pattern.compile(REGEX_DYNAMIC_TAG_SEGMENT);

  /** Placeholder substituted for collapsed dynamic IDs inside metric tags. */
  public static final String PLACEHOLDER_DYNAMIC_ID = "{id}";

  /** Overflow bucket tag emitted when distinct tag values exceed {@link #MAX_TAG_CARDINALITY}. */
  public static final String TAG_OVERFLOW_OTHER = "other";

  /** Maximum character length permitted for sanitized Micrometer tag values. */
  public static final int MAX_TAG_LENGTH = 64;

  /** Maximum distinct values tracked per Micrometer tag dimension before collapsing. */
  public static final int MAX_TAG_CARDINALITY = 100;

  /** Metric name counting HMAC-SHA256 signed local download verifications. */
  public static final String METRIC_STORAGE_SIGNED_VERIFY = "nwvmc.storage.signed.verify";

  /** Metric name counting GraphQL mutation executions. */
  public static final String METRIC_GRAPHQL_MUTATIONS = "nwvmc.graphql.mutations";

  /** Metric name counting Redis multi-pod cluster SPI operations. */
  public static final String METRIC_CLUSTER_REDIS_OPS = "nwvmc.cluster.redis.ops";

  /** Metric tag key identifying the cluster subsystem component. */
  public static final String TAG_SUBSYSTEM = "subsystem";

  /** Fallback tag value emitted when an operation or outcome label is null. */
  public static final String VALUE_UNKNOWN = "unknown";

  /** Metric outcome tag value denoting accepted or successful execution. */
  public static final String OUTCOME_ALLOWED = "allowed";

  /** Metric outcome tag value denoting rejected or failed execution. */
  public static final String OUTCOME_DENIED = "denied";

  private MetricConstant() {
    throw new UnsupportedOperationException(
        io.github.natswarchuan.common.constant.CommonConstant.MSG_UTILITY_CLASS);
  }
}

