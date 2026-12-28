package io.github.natswarchuan.core.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.RetryConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.EntityRetry;
import io.github.natswarchuan.core.util.CircuitBreakerErrorFilterUtil;
import io.github.natswarchuan.exception.RetryExhaustedException;
import io.github.natswarchuan.exception.util.ExceptionCauseUnwrapperUtil;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import java.lang.reflect.Method;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * High-performance Retry Helper integrating Resilience4j into Dynamic Controller Proxy invocations.
 *
 * <p>Enforces exponential backoff and transparent recovery on Java 21 Virtual Threads.
 *
 * <p><strong>Warning:</strong> Avoid placing {@link EntityRetry} on non-idempotent mutating
 * operations (e.g., unguarded {@code POST} creations or payments) without {@code @Idempotent} or
 * upstream idempotency keys, as transient timeouts may duplicate side effects.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DeclarativeRetryHelper {

  private final ConcurrentHashMap<String, Retry> retryRegistryMap = new ConcurrentHashMap<>();

  /**
   * Executes a supplier under the configured Retry policy if active, or directly if unannotated.
   * Restores the thread interrupt flag when an {@link InterruptedException} cause is encountered.
   *
   * @param <T> result type
   * @param retry active Resilience4j Retry instance (can be null)
   * @param operation target execution supplier
   * @return execution result
   * @throws Throwable when attempts exhaust or non-retryable error occurs
   */
  public <T> T executeWithRetry(final Retry retry, final Supplier<T> operation) throws Throwable {
    if (Objects.isNull(retry)) {
      return operation.get();
    }

    try {
      return Retry.decorateSupplier(retry, operation).get();
    } catch (final Throwable ex) {
      restoreInterruptIfNeeded(ex);
      if (CircuitBreakerErrorFilterUtil.isClientBusinessError(ex)) {
        throw ExceptionCauseUnwrapperUtil.unwrapReflectiveWrapper(ex);
      }
      log.error(
          RetryConstant.LOG_RETRY_EXHAUSTED, retry.getRetryConfig().getMaxAttempts(), retry.getName());
      throw new RetryExhaustedException(RetryConstant.MSG_RETRY_EXHAUSTED, ex);
    }
  }

  /** Restores current thread interrupt flag if {@code throwable} or its direct cause was interrupted. */
  public void restoreInterruptIfNeeded(final Throwable throwable) {
    if (throwable instanceof InterruptedException) {
      Thread.currentThread().interrupt();
      return;
    }
    if (Objects.isNull(throwable)) {
      return;
    }
    if (throwable.getCause() instanceof InterruptedException) {
      Thread.currentThread().interrupt();
    }
  }

  /**
   * Resolves or dynamically registers a Retry instance for target entity or method annotation.
   *
   * @param controllerInterface controller interface class
   * @param method invoked method descriptor
   * @param entityClass entity type
   * @return active Retry or null if unannotated
   */
  public Retry resolveRetry(
      final Class<?> controllerInterface,
      final Method method,
      final Class<?> entityClass
  ) {
    final EntityRetry annotation = resolveAnnotation(controllerInterface, method);
    if (Objects.isNull(annotation)) {
      return null;
    }

    final String retryName = resolveRetryName(annotation, entityClass, method);
    return retryRegistryMap.computeIfAbsent(retryName, k -> createRetryInstance(k, annotation));
  }

  /**
   * Resolves effective EntityRetry annotation with method-level precedence.
   *
   * @param controllerInterface controller interface class
   * @param method invoked method
   * @return annotation or null
   */
  public EntityRetry resolveAnnotation(final Class<?> controllerInterface, final Method method) {
    if (method.isAnnotationPresent(EntityRetry.class)) {
      return method.getAnnotation(EntityRetry.class);
    }
    if (controllerInterface.isAnnotationPresent(EntityRetry.class)) {
      return controllerInterface.getAnnotation(EntityRetry.class);
    }
    return null;
  }

  /**
   * Resolves logical retry configuration name.
   *
   * @param annotation annotation definition
   * @param entityClass target entity class
   * @param method invoked method
   * @return resolved unique string name
   */
  public String resolveRetryName(
      final EntityRetry annotation,
      final Class<?> entityClass,
      final Method method
  ) {
    final String customName = annotation.name();
    if (Objects.isNull(customName)) {
      return entityClass.getSimpleName() + CommonConstant.UNDERSCORE_SEPARATOR + method.getName();
    }
    final String trimmed = customName.trim();
    if (trimmed.isEmpty()) {
      return entityClass.getSimpleName() + CommonConstant.UNDERSCORE_SEPARATOR + method.getName();
    }
    return trimmed;
  }

  /**
   * Creates a Resilience4j Retry instance with configured exponential backoff.
   *
   * @param name retry name
   * @param annotation annotation containing parameters
   * @return configured Retry instance
   */
  public Retry createRetryInstance(final String name, final EntityRetry annotation) {
    final IntervalFunction intervalFunction = IntervalFunction.ofExponentialBackoff(
        annotation.waitDurationMs(),
        annotation.backoffMultiplier()
    );

    final RetryConfig config = RetryConfig.custom()
        .maxAttempts(annotation.maxAttempts())
        .intervalFunction(intervalFunction)
        .retryOnException(this::isRetryableException)
        .build();

    final RetryRegistry registry = RetryRegistry.of(config);
    return registry.retry(name);
  }

  /**
   * Excludes deterministic 4xx business exceptions from transient retries while permitting 5xx
   * business faults and infrastructure runtime errors to retry.
   *
   * @param throwable exception raised during execution
   * @return {@code true} if retry should be attempted
   */
  public boolean isRetryableException(final Throwable throwable) {
    return !CircuitBreakerErrorFilterUtil.isClientBusinessError(throwable);
  }
}

