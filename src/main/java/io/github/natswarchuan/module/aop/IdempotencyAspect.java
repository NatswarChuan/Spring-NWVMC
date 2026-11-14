package io.github.natswarchuan.module.aop;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.Idempotent;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.exception.custom.ConflictBusinessException;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;

/**
 * Aspect enforcing distributed idempotency semantics using HTTP {@code X-Idempotency-Key}.
 *
 * <p>Prevents duplicate execution of non-idempotent operations across high-concurrency environments.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@Aspect
@AutoComponent
@RequiredArgsConstructor
public class IdempotencyAspect {

  private final ControllerToApiProperties frameworkProperties;
  private final Map<String, Long> idempotencyKeyStore = new ConcurrentHashMap<>();

  /**
   * Around advice verifying idempotency token presence and ensuring uniqueness.
   *
   * @param joinPoint join point context
   * @param idempotent annotation descriptor
   * @return invocation output
   * @throws Throwable if underlying method throws or if duplicate key is detected
   */
  @Around("@within(idempotent) || @annotation(idempotent)")
  public Object enforceIdempotency(
      final ProceedingJoinPoint joinPoint,
      final Idempotent idempotent) throws Throwable {
    if (!isIdempotencyActive()) {
      return joinPoint.proceed();
    }

    final String key = extractIdempotencyKey();
    if (Objects.isNull(key)) {
      return joinPoint.proceed();
    }
    if (key.isBlank()) {
      return joinPoint.proceed();
    }

    checkAndRegisterKey(key);
    try {
      final Object result = joinPoint.proceed();
      markKeyCompleted(key);
      return result;
    } catch (final Throwable throwable) {
      removeKeyOnFailure(key);
      throw throwable;
    }
  }

  /**
   * Validates key existence, prevents concurrent in-flight race execution,
   * and records active processing token.
   *
   * @param key idempotency key token
   * @throws ConflictBusinessException if key is in-flight or within TTL window
   */
  public void checkAndRegisterKey(final String key) {
    log.info(LogConstant.START_METHOD_WITH_PARAM, AopConstant.OP_IDEMPOTENCY, key);
    final long currentTime = System.currentTimeMillis();
    final Long previousTime = idempotencyKeyStore.putIfAbsent(key, AopConstant.IN_FLIGHT_SENTINEL_TIMESTAMP);

    if (Objects.nonNull(previousTime)) {
      if (Objects.equals(previousTime, AopConstant.IN_FLIGHT_SENTINEL_TIMESTAMP)) {
        log.warn(LogConstant.LOG_WARN_BUSINESS, "CONFLICT", ErrorConstant.ERR_CONCURRENT_IDEMPOTENT_IN_FLIGHT, key);
        throw new ConflictBusinessException(
            AopConstant.HEADER_IDEMPOTENCY_KEY,
            ErrorConstant.MSG_CONCURRENT_IDEMPOTENT_IN_FLIGHT
        );
      }
      final long elapsed = currentTime - previousTime;
      final long ttlMillis = resolveTtlSeconds() * 1000L;
      if (elapsed < ttlMillis) {
        log.warn(LogConstant.LOG_WARN_BUSINESS, "CONFLICT", AopConstant.ERR_IDEMPOTENCY_CONFLICT, key);
        throw new ConflictBusinessException(AopConstant.HEADER_IDEMPOTENCY_KEY, AopConstant.MSG_IDEMPOTENCY_CONFLICT);
      }
      idempotencyKeyStore.put(key, AopConstant.IN_FLIGHT_SENTINEL_TIMESTAMP);
    }

    log.info(LogConstant.FINISH_METHOD, AopConstant.OP_IDEMPOTENCY);
  }

  /**
   * Marks in-flight request completed and updates timestamp for TTL window tracking.
   *
   * @param key idempotency key token
   */
  public void markKeyCompleted(final String key) {
    if (Objects.nonNull(key)) {
      idempotencyKeyStore.put(key, System.currentTimeMillis());
    }
  }

  /**
   * Cleans up token if underlying processing failed, allowing retry.
   *
   * @param key idempotency key token
   */
  public void removeKeyOnFailure(final String key) {
    if (Objects.nonNull(key)) {
      idempotencyKeyStore.remove(key);
    }
  }

  /**
   * Extracts idempotency key string from current servlet HTTP request header.
   *
   * @return key string or null if absent
   */
  public String extractIdempotencyKey() {
    final DynamicHttpRequest request = SpringRuntimeBridge.getCurrentHttpRequest();
    if (Objects.isNull(request)) {
      return null;
    }
    return request.getHeader(AopConstant.HEADER_IDEMPOTENCY_KEY);
  }

  /**
   * Resolves configured time-to-live duration in seconds.
   *
   * @return ttl duration in seconds
   */
  public long resolveTtlSeconds() {
    if (Objects.isNull(frameworkProperties.getAop())) {
      return AopConstant.DEFAULT_IDEMPOTENCY_TTL_SECONDS;
    }
    return frameworkProperties.getAop().getIdempotencyTtlSeconds();
  }

  /**
   * Checks whether idempotency feature is enabled globally.
   *
   * @return {@code true} if active
   */
  public boolean isIdempotencyActive() {
    if (Objects.isNull(frameworkProperties.getAop())) {
      return false;
    }
    return frameworkProperties.getAop().isIdempotencyEnabled();
  }
}
