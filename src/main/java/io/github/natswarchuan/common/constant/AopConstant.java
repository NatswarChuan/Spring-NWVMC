package io.github.natswarchuan.common.constant;

/**
 * Constants governing declarative Aspect-Oriented Programming (AOP) capabilities
 * including audit trailing, distributed idempotency and execution profiling.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public final class AopConstant {

  private AopConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** HTTP header carrying unique idempotency token. */
  public static final String HEADER_IDEMPOTENCY_KEY = "X-Idempotency-Key";

  /** Error code emitted when duplicate idempotent invocation is detected. */
  public static final String ERR_IDEMPOTENCY_CONFLICT = "error.idempotency.conflict";

  /** Message returned when duplicate idempotent invocation is detected. */
  public static final String MSG_IDEMPOTENCY_CONFLICT =
      "A concurrent or identical request with this idempotency key is already processed or in-flight";

  /** Log operation identifier for audit trailing aspect. */
  public static final String OP_AUDIT_TRAIL = "auditTrailAspect";

  /** Log operation identifier for idempotency enforcement aspect. */
  public static final String OP_IDEMPOTENCY = "idempotencyAspect";

  /** Log operation identifier for execution duration profiling aspect. */
  public static final String OP_EXECUTION_PROFILING = "executionProfilingAspect";

  /** Default slow query execution threshold in milliseconds. */
  public static final long DEFAULT_SLOW_THRESHOLD_MS = 500L;

  /** Default time-to-live for idempotency keys in seconds (5 minutes). */
  public static final long DEFAULT_IDEMPOTENCY_TTL_SECONDS = 300L;

  /** Default mask pattern for sensitive field values. */
  public static final String MASK_DEFAULT_PATTERN = "******";

  /** Action label for entity creation audit. */
  public static final String AUDIT_ACTION_CREATE = "CREATE";

  /** Action label for entity update audit. */
  public static final String AUDIT_ACTION_UPDATE = "UPDATE";

  /** Sentinel timestamp value indicating an idempotent request is currently processing in-flight. */
  public static final long IN_FLIGHT_SENTINEL_TIMESTAMP = -1L;

  /** Action label for entity deletion audit. */
  public static final String AUDIT_ACTION_DELETE = "DELETE";

  /** Delimiter used in field change string representations. */
  public static final String DIFF_ARROW_DELIMITER = " -> ";

  /** Separator used between field name and value diff. */
  public static final String DIFF_FIELD_SEPARATOR = ": ";

  /** Standard 24-hour idempotency TTL duration in seconds. */
  public static final long SECONDS_PER_DAY = 86400L;

  /** Log operation identifier for dynamic proxy idempotency enforcement. */
  public static final String OP_PROXY_IDEMPOTENCY = "proxyIdempotency";

  /** AspectJ pointcut expression matching class-level or method-level {@code @Idempotent}. */
  public static final String POINTCUT_IDEMPOTENT =
      "@within(io.github.natswarchuan.core.annotation.Idempotent)"
          + " || @annotation(io.github.natswarchuan.core.annotation.Idempotent)";

  /** Message emitted when both Idempotency-Key and X-Idempotency-Key headers conflict. */
  public static final String MSG_CONFLICTING_IDEMPOTENCY_HEADERS =
      "Conflicting Idempotency-Key and X-Idempotency-Key header values supplied";

  /** Default tenant namespace prefix when scoping idempotency keys without an active tenant. */
  public static final String DEFAULT_TENANT_SCOPE = "default";

  /** Default operation scope token when scoping AOP idempotency keys. */
  public static final String DEFAULT_OPERATION_SCOPE = "aop";
}

