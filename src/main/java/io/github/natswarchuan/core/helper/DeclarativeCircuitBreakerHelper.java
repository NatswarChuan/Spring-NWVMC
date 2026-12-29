package io.github.natswarchuan.core.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.EntityCircuitBreaker;
import io.github.natswarchuan.core.util.CircuitBreakerErrorFilterUtil;
import io.github.natswarchuan.common.constant.CircuitBreakerConstant;
import io.github.natswarchuan.exception.CircuitBreakerOpenException;
import io.github.natswarchuan.module.metrics.constant.MetricConstant;
import io.github.natswarchuan.module.metrics.helper.DynamicEntityMetricsHelper;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * High-performance Circuit Breaker Registry and Evaluator Helper.
 *
 * <p>Integrates Resilience4j circuit breakers into dynamic proxy invocations, guarding
 * against cascading failures under high concurrency without requiring manual try-catch wrappers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class DeclarativeCircuitBreakerHelper {

  private final ConcurrentHashMap<String, CircuitBreaker> circuitBreakers = new ConcurrentHashMap<>();
  private final ConcurrentHashMap<String, String> circuitOwners = new ConcurrentHashMap<>();
  private final DynamicEntityMetricsHelper metricsHelper;
  private final CircuitBreakerRegistry sharedRegistry;
  private final boolean useFqcnNames;

  /** Initializes circuit breaker registry with FQCN naming and default Resilience4j registry. */
  public DeclarativeCircuitBreakerHelper() {
    this(null, CircuitBreakerRegistry.ofDefaults(), true);
  }

  /** Initializes circuit breaker registry with Micrometer state gauge reporting and FQCN naming. */
  public DeclarativeCircuitBreakerHelper(final DynamicEntityMetricsHelper metricsHelper) {
    this(metricsHelper, CircuitBreakerRegistry.ofDefaults(), true);
  }

  /** Initializes circuit breaker helper binding host registry and optional FQCN naming. */
  public DeclarativeCircuitBreakerHelper(
      final DynamicEntityMetricsHelper metricsHelper,
      final CircuitBreakerRegistry sharedRegistry,
      final boolean useFqcnNames) {
    this.metricsHelper = metricsHelper;
    this.sharedRegistry =
        Objects.requireNonNullElseGet(sharedRegistry, CircuitBreakerRegistry::ofDefaults);
    this.useFqcnNames = useFqcnNames;
  }

  /**
   * Evaluates circuit breaker state before executing target method.
   *
   * @param circuitBreaker target CircuitBreaker instance
   * @throws CircuitBreakerOpenException when circuit is OPEN
   */
  public void acquirePermission(final CircuitBreaker circuitBreaker) {
    if (Objects.isNull(circuitBreaker)) {
      return;
    }
    if (!circuitBreaker.tryAcquirePermission()) {
      publishStateMetric(circuitBreaker);
      log.warn(
          CircuitBreakerConstant.LOG_CIRCUIT_BREAKER_TRIPPED,
          circuitBreaker.getName(),
          circuitBreaker.getState(),
          circuitBreaker.getMetrics().getNumberOfFailedCalls()
      );
      throw new CircuitBreakerOpenException(circuitBreaker.getName());
    }
    publishStateMetric(circuitBreaker);
  }

  /**
   * Records successful execution on target circuit breaker.
   *
   * @param circuitBreaker target CircuitBreaker instance
   * @param durationNanos execution elapsed duration in nanoseconds
   */
  public void recordSuccess(final CircuitBreaker circuitBreaker, final long durationNanos) {
    if (Objects.nonNull(circuitBreaker)) {
      circuitBreaker.onSuccess(durationNanos, java.util.concurrent.TimeUnit.NANOSECONDS);
      publishStateMetric(circuitBreaker);
    }
  }

  /**
   * Records failure on target circuit breaker.
   *
   * @param circuitBreaker target CircuitBreaker instance
   * @param durationNanos execution elapsed duration in nanoseconds
   * @param throwable cause of failure
   */
  public void recordFailure(final CircuitBreaker circuitBreaker, final long durationNanos, final Throwable throwable) {
    if (Objects.nonNull(circuitBreaker)) {
      circuitBreaker.onError(durationNanos, java.util.concurrent.TimeUnit.NANOSECONDS, throwable);
      publishStateMetric(circuitBreaker);
    }
  }

  /**
   * Publishes current circuit breaker state code to Micrometer gauge when configured.
   *
   * @param circuitBreaker active Resilience4j instance
   */
  public void publishStateMetric(final CircuitBreaker circuitBreaker) {
    if (Objects.isNull(metricsHelper)) {
      return;
    }
    metricsHelper.recordCircuitBreakerState(
        circuitBreaker.getName(), resolveStateCode(circuitBreaker.getState()));
  }

  /**
   * Maps Resilience4j state enum values to integer Micrometer gauge codes.
   *
   * @param state Resilience4j state
   * @return integer gauge state code
   */
  public int resolveStateCode(final CircuitBreaker.State state) {
    if (Objects.equals(state, CircuitBreaker.State.CLOSED)) {
      return MetricConstant.CB_STATE_CLOSED;
    }
    if (Objects.equals(state, CircuitBreaker.State.HALF_OPEN)) {
      return MetricConstant.CB_STATE_HALF_OPEN;
    }
    return MetricConstant.CB_STATE_OPEN;
  }

  /**
   * Resolves or dynamically registers a CircuitBreaker for target entity or method annotation.
   *
   * @param controllerInterface controller interface class
   * @param method invoked method descriptor
   * @param entityClass entity type
   * @return active CircuitBreaker or null if unannotated
   */
  public CircuitBreaker resolveCircuitBreaker(
      final Class<?> controllerInterface,
      final Method method,
      final Class<?> entityClass
  ) {
    final EntityCircuitBreaker annotation = resolveAnnotation(controllerInterface, method);
    if (Objects.isNull(annotation)) {
      return null;
    }

    final String circuitName = resolveCircuitName(annotation, entityClass, method);
    return circuitBreakers.computeIfAbsent(circuitName, k -> createCircuitBreaker(k, annotation));
  }

  /**
   * Resolves effective EntityCircuitBreaker annotation with method-level precedence.
   *
   * @param controllerInterface controller interface class
   * @param method invoked method
   * @return annotation or null
   */
  public EntityCircuitBreaker resolveAnnotation(final Class<?> controllerInterface, final Method method) {
    if (method.isAnnotationPresent(EntityCircuitBreaker.class)) {
      return method.getAnnotation(EntityCircuitBreaker.class);
    }
    if (controllerInterface.isAnnotationPresent(EntityCircuitBreaker.class)) {
      return controllerInterface.getAnnotation(EntityCircuitBreaker.class);
    }
    return null;
  }

  /**
   * Resolves logical circuit breaker name.
   *
   * @param annotation annotation definition
   * @param entityClass target entity class
   * @param method invoked method
   * @return resolved unique string name
   */
  public String resolveCircuitName(
      final EntityCircuitBreaker annotation,
      final Class<?> entityClass,
      final Method method
  ) {
    final String trimmed = extractTrimmedCircuitName(annotation.name());
    if (!trimmed.isEmpty()) {
      return trimmed;
    }
    final String baseName = resolveEntitySegment(entityClass);
    final String resolved = baseName + CommonConstant.UNDERSCORE_SEPARATOR + method.getName();
    warnOnSimpleNameCollision(resolved, entityClass.getName());
    return resolved;
  }

  /** Returns FQCN when {@code useFqcnNames} is enabled, otherwise simple class name. */
  public String resolveEntitySegment(final Class<?> entityClass) {
    if (this.useFqcnNames) {
      return entityClass.getName();
    }
    return entityClass.getSimpleName();
  }

  /** Logs a warning only when two distinct classes resolve to the same circuit breaker name. */
  public void warnOnSimpleNameCollision(final String circuitName, final String entityFqcn) {
    final String previousOwner = circuitOwners.putIfAbsent(circuitName, entityFqcn);
    if (Objects.isNull(previousOwner)) {
      return;
    }
    if (!Objects.equals(previousOwner, entityFqcn)) {
      log.warn(CircuitBreakerConstant.LOG_CIRCUIT_NAME_COLLISION, circuitName, previousOwner, entityFqcn);
    }
  }

  /**
   * Extracts a trimmed non-null circuit breaker name or empty string.
   *
   * @param customName raw custom name from annotation
   * @return trimmed text or empty string
   */
  public String extractTrimmedCircuitName(final String customName) {
    if (Objects.isNull(customName)) {
      return CommonConstant.EMPTY_STRING;
    }
    return customName.trim();
  }

  /**
   * Creates a Resilience4j CircuitBreaker with configured thresholds.
   *
   * @param name circuit breaker name
   * @param annotation annotation containing parameters
   * @return configured CircuitBreaker instance
   */
  public CircuitBreaker createCircuitBreaker(final String name, final EntityCircuitBreaker annotation) {
    final CircuitBreakerConfig config = CircuitBreakerConfig.custom()
        .failureRateThreshold(annotation.failureRateThreshold())
        .waitDurationInOpenState(Duration.ofSeconds(annotation.waitDurationInOpenStateSeconds()))
        .slidingWindowSize(annotation.slidingWindowSize())
        .permittedNumberOfCallsInHalfOpenState(annotation.permittedNumberOfCallsInHalfOpenState())
        .ignoreException(CircuitBreakerErrorFilterUtil::isClientBusinessError)
        .build();
    return this.sharedRegistry.circuitBreaker(name, config);
  }

  /**
   * Retrieves telemetry status for all active registered CircuitBreakers.
   *
   * @return list of status dtos
   */
  public java.util.List<io.github.natswarchuan.core.resilience.dto.CircuitBreakerStatusDto> getAllCircuitBreakerStatuses() {
    final java.util.List<io.github.natswarchuan.core.resilience.dto.CircuitBreakerStatusDto> statuses = new java.util.ArrayList<>();
    for (final java.util.Map.Entry<String, CircuitBreaker> entry : circuitBreakers.entrySet()) {
      final CircuitBreaker cb = entry.getValue();
      final CircuitBreaker.Metrics metrics = cb.getMetrics();
      final io.github.natswarchuan.core.resilience.dto.CircuitBreakerStatusDto dto =
          io.github.natswarchuan.core.resilience.dto.CircuitBreakerStatusDto.builder()
              .circuitBreakerName(cb.getName())
              .state(cb.getState().name())
              .failureRate(metrics.getFailureRate())
              .failureRateThreshold(cb.getCircuitBreakerConfig().getFailureRateThreshold())
              .numberOfSuccessfulCalls(metrics.getNumberOfSuccessfulCalls())
              .numberOfFailedCalls(metrics.getNumberOfFailedCalls())
              .numberOfNotPermittedCalls(metrics.getNumberOfNotPermittedCalls())
              .build();
      statuses.add(dto);
    }
    return statuses;
  }
}

