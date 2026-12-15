package io.github.natswarchuan.core.proxy.dto;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import lombok.Builder;
import lombok.Getter;

/**
 * Immutable parameter object encapsulating dynamic proxy guard acquisition inputs after resilience
 * permissions are resolved so guard acquisition methods stay within three parameters.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-14
 */
@Getter
@Builder
public final class ProxyGuardAcquireRequestDto {

  /** Managed JPA entity class owned by the target proxy controller. */
  private final Class<?> entityClass;

  /** Encapsulated dynamic proxy invocation request descriptor. */
  private final ProxyProtectedInvocationDto invocation;

  /** Resolved Resilience4j circuit breaker instance (nullable). */
  private final CircuitBreaker circuitBreaker;

  /** Resolved Resilience4j retry instance (nullable). */
  private final Retry retry;

  /** Nanosecond start timestamp captured before acquiring runtime guards. */
  private final long startNanos;
}
