package io.github.natswarchuan.core.proxy.dto;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import java.lang.reflect.Method;
import lombok.Builder;
import lombok.Getter;

/**
 * Immutable guard execution context captured before dispatching a protected proxy controller
 * operation so security, rate-limit, idempotency, circuit breaker, retry, and metrics travel
 * together in a single parameter object.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Getter
@Builder
public final class ProxyGuardContextDto {

  /** Simple entity class name used in metrics and telemetry labels. */
  private final String entitySimpleName;

  /** Invoked controller method descriptor. */
  private final Method method;

  /** Simple invoked method name. */
  private final String methodName;

  /** Acquired idempotency guard token (nullable). */
  private final IdempotencyGuardTokenDto idempotencyToken;

  /** Resolved Resilience4j circuit breaker (nullable). */
  private final CircuitBreaker circuitBreaker;

  /** Whether a circuit-breaker execution permit was acquired. */
  private final boolean permitAcquired;

  /** Resolved Resilience4j retry instance (nullable). */
  private final Retry retry;

  /** Nanosecond start timestamp captured prior to guard acquisition. */
  private final long startNanos;
}
