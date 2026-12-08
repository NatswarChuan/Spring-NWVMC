package io.github.natswarchuan.core.proxy.dto;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.lang.reflect.Method;
import lombok.Builder;
import lombok.Getter;

/**
 * Immutable outcome context object used by {@link
 * io.github.natswarchuan.core.proxy.handler.ControllerProxyInvocationHandler} to finalize responses,
 * idempotency locks, circuit breakers, and Micrometer metrics without exceeding parameter limits.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Getter
@Builder
public final class ProxyInvocationOutcomeDto {

  /** Simple entity class name for metrics and audit telemetry. */
  private final String entitySimpleName;

  /** Invoked controller method descriptor. */
  private final Method method;

  /** Simple invoked method name. */
  private final String methodName;

  /** Active idempotency guard token acquired before execution (nullable). */
  private final IdempotencyGuardTokenDto idempotencyToken;

  /** Active Resilience4j circuit breaker (nullable). */
  private final CircuitBreaker circuitBreaker;

  /** Whether circuit-breaker execution permission was acquired prior to invocation. */
  private final boolean permitAcquired;

  /** Raw result returned by the target service/override (nullable on failure). */
  private final Object rawResult;

  /** System nanoTime captured before invocation start. */
  private final long startNanos;

  /** Failure cause caught during invocation (nullable on success). */
  private final Throwable failureCause;
}
