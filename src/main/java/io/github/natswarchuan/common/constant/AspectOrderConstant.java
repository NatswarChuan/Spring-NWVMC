package io.github.natswarchuan.common.constant;

/**
 * Constants defining deterministic Spring AOP advisor execution precedence across framework
 * aspects so datasource routing, locking, idempotency, caching, profiling, and audit trailing
 * execute cleanly outside transaction boundaries.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-03
 */
public final class AspectOrderConstant {

  /**
   * Positive base offset keeping framework aspects strictly after Spring's {@code
   * ExposeInvocationInterceptor} ({@code Integer.MIN_VALUE + 1}) so AspectJ pointcut argument
   * bindings never fail with an unbound {@code JoinPointMatch}.
   */
  public static final int PRECEDENCE_BASE_OFFSET = 100;

  /** Precedence step increment separating ordered AOP interceptors. */
  public static final int PRECEDENCE_STEP_TEN = 10;

  /** Precedence offset for distributed lock acquisition after datasource routing. */
  public static final int PRECEDENCE_OFFSET_LOCK = 10;

  /** Precedence offset for idempotency enforcement after distributed lock acquisition. */
  public static final int PRECEDENCE_OFFSET_IDEMPOTENCY = 20;

  /** Precedence offset for declarative caching after idempotency verification. */
  public static final int PRECEDENCE_OFFSET_AUTO_CACHE = 30;

  /** Precedence offset for execution profiling after declarative caching. */
  public static final int PRECEDENCE_OFFSET_PROFILING = 40;

  /** Precedence offset for audit trail capture after execution profiling. */
  public static final int PRECEDENCE_OFFSET_AUDIT_TRAIL = 50;

  /** Highest precedence assigned to {@code DataSourceRoutingAspect}, after invocation exposure. */
  public static final int ORDER_DATASOURCE_ROUTING =
      Integer.MIN_VALUE + PRECEDENCE_BASE_OFFSET;

  /** Precedence assigned to {@code DistributedLockAspect}. */
  public static final int ORDER_DISTRIBUTED_LOCK =
      ORDER_DATASOURCE_ROUTING + PRECEDENCE_OFFSET_LOCK;

  /** Precedence assigned to {@code IdempotencyAspect}. */
  public static final int ORDER_IDEMPOTENCY =
      ORDER_DATASOURCE_ROUTING + PRECEDENCE_OFFSET_IDEMPOTENCY;

  /** Precedence assigned to {@code AutoCacheAspect}. */
  public static final int ORDER_AUTO_CACHE =
      ORDER_DATASOURCE_ROUTING + PRECEDENCE_OFFSET_AUTO_CACHE;

  /** Precedence assigned to {@code ExecutionProfilingAspect}. */
  public static final int ORDER_EXECUTION_PROFILING =
      ORDER_DATASOURCE_ROUTING + PRECEDENCE_OFFSET_PROFILING;

  /** Precedence assigned to {@code EntityAuditTrailAspect}. */
  public static final int ORDER_AUDIT_TRAIL =
      ORDER_DATASOURCE_ROUTING + PRECEDENCE_OFFSET_AUDIT_TRAIL;

  private AspectOrderConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }
}
