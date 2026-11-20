package io.github.natswarchuan.module.aop.aspect;


import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.Idempotent;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.exception.ConflictBusinessException;
import io.github.natswarchuan.module.idempotent.helper.IdempotencyManagerHelper;
import io.github.natswarchuan.module.idempotent.provider.IdempotencyStoreProvider;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;

/**
 * Aspect enforcing distributed idempotency semantics using HTTP {@code X-Idempotency-Key} backed
 * by the configured {@link IdempotencyStoreProvider} SPI.
 *
 * <p>Prevents duplicate execution of non-idempotent operations across high-concurrency environments.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-06
 */
@Slf4j
@Aspect
@AutoComponent
public class IdempotencyAspect {

  private final ControllerToApiProperties frameworkProperties;
  private final IdempotencyStoreProvider idempotencyStoreProvider;

  /**
   * Single-argument constructor defaulting to the built-in {@link IdempotencyManagerHelper} store
   * for isolated unit tests.
   *
   * @param frameworkProperties framework AOP configuration properties
   */
  public IdempotencyAspect(final ControllerToApiProperties frameworkProperties) {
    this(frameworkProperties, new IdempotencyManagerHelper());
  }

  /**
   * Primary DI constructor wiring a host-supplied or default {@link IdempotencyStoreProvider}.
   *
   * @param frameworkProperties framework AOP configuration properties
   * @param idempotencyStoreProvider pluggable idempotency store SPI
   */
  public IdempotencyAspect(
      final ControllerToApiProperties frameworkProperties,
      final IdempotencyStoreProvider idempotencyStoreProvider) {
    this.frameworkProperties = frameworkProperties;
    if (Objects.nonNull(idempotencyStoreProvider)) {
      this.idempotencyStoreProvider = idempotencyStoreProvider;
      return;
    }
    this.idempotencyStoreProvider = new IdempotencyManagerHelper();
  }

  /**
   * Around advice enforcing {@link Idempotent} annotation attributes resolved from method or class.
   *
   * @param joinPoint join point context
   * @return invocation output
   * @throws Throwable if underlying method throws or if duplicate key is detected
   */
  @Around(AopConstant.POINTCUT_IDEMPOTENT)
  public Object enforceAnnotatedIdempotency(final ProceedingJoinPoint joinPoint) throws Throwable {
    final Idempotent effective = resolveEffectiveIdempotent(joinPoint);
    return enforceIdempotency(joinPoint, effective);
  }

  /**
   * Executes idempotency validation and deduplication for an invocation using annotation overrides.
   *
   * @param joinPoint join point context
   * @param idempotent annotation descriptor (nullable; defaults apply)
   * @return invocation output
   * @throws Throwable if underlying method throws or if duplicate key is detected
   */
  public Object enforceIdempotency(
      final ProceedingJoinPoint joinPoint, final Idempotent idempotent) throws Throwable {
    if (!isIdempotencyActive()) {
      return joinPoint.proceed();
    }
    final String headerName = resolveHeaderName(idempotent);
    final String key = extractIdempotencyKey(headerName);
    if (Objects.isNull(key)) {
      return joinPoint.proceed();
    }
    if (key.isBlank()) {
      return joinPoint.proceed();
    }
    final long effectiveTtl = resolveEffectiveTtlSeconds(idempotent);
    checkAndRegisterKey(key, effectiveTtl);
    try {
      final Object result = joinPoint.proceed();
      idempotencyStoreProvider.markInFlightKeyCompleted(key, effectiveTtl);
      return result;
    } catch (final Throwable throwable) {
      removeKeyOnFailure(key);
      throw throwable;
    }
  }

  /**
   * Validates key existence using configured default TTL duration.
   *
   * @param key idempotency key token
   * @throws ConflictBusinessException if key is in-flight or within TTL window
   */
  public void checkAndRegisterKey(final String key) {
    checkAndRegisterKey(key, resolveTtlSeconds());
  }

  /**
   * Validates key existence, prevents concurrent in-flight race execution, and records active
   * processing token with explicit TTL duration.
   *
   * @param key idempotency key token
   * @param ttlSeconds configured time-to-live duration in seconds
   * @throws ConflictBusinessException if key is in-flight or within TTL window
   */
  public void checkAndRegisterKey(final String key, final long ttlSeconds) {
    log.debug(LogConstant.START_METHOD_WITH_PARAM, AopConstant.OP_IDEMPOTENCY, key);
    final boolean claimed = idempotencyStoreProvider.claimInFlightKey(key, ttlSeconds);
    if (!claimed) {
      throw new ConflictBusinessException(
          AopConstant.HEADER_IDEMPOTENCY_KEY, AopConstant.MSG_IDEMPOTENCY_CONFLICT);
    }
    log.debug(LogConstant.FINISH_METHOD, AopConstant.OP_IDEMPOTENCY);
  }

  /**
   * Marks in-flight request completed and updates timestamp for TTL window tracking.
   *
   * @param key idempotency key token
   */
  public void markKeyCompleted(final String key) {
    if (Objects.nonNull(key)) {
      idempotencyStoreProvider.markInFlightKeyCompleted(key, resolveTtlSeconds());
    }
  }

  /**
   * Cleans up token if underlying processing failed, allowing retry.
   *
   * @param key idempotency key token
   */
  public void removeKeyOnFailure(final String key) {
    if (Objects.nonNull(key)) {
      idempotencyStoreProvider.removeInFlightKeyOnFailure(key);
    }
  }

  /**
   * Resolves effective {@link Idempotent} metadata with method precedence over declaring target.
   *
   * @param joinPoint intercepted AOP join point
   * @return resolved {@link Idempotent} annotation or {@code null}
   */
  public Idempotent resolveEffectiveIdempotent(final ProceedingJoinPoint joinPoint) {
    if (Objects.isNull(joinPoint)) {
      return null;
    }
    final Signature signature = joinPoint.getSignature();
    if (signature instanceof MethodSignature methodSignature) {
      final Idempotent onMethod =
          AnnotationReflectionUtil.findAnnotation(methodSignature.getMethod(), Idempotent.class);
      if (Objects.nonNull(onMethod)) {
        return onMethod;
      }
    }
    final Object target = joinPoint.getTarget();
    if (Objects.isNull(target)) {
      return null;
    }
    return AnnotationReflectionUtil.findAnnotation(target.getClass(), Idempotent.class);
  }

  /**
   * Resolves HTTP header name from {@link Idempotent} or framework default header.
   *
   * @param idempotent annotation metadata (nullable)
   * @return HTTP header name containing the idempotency token
   */
  public String resolveHeaderName(final Idempotent idempotent) {
    if (Objects.isNull(idempotent)) {
      return AopConstant.HEADER_IDEMPOTENCY_KEY;
    }
    final String configuredHeader = idempotent.headerName();
    if (Objects.isNull(configuredHeader)) {
      return AopConstant.HEADER_IDEMPOTENCY_KEY;
    }
    if (configuredHeader.isBlank()) {
      return AopConstant.HEADER_IDEMPOTENCY_KEY;
    }
    return configuredHeader;
  }

  /**
   * Resolves effective idempotency TTL seconds honoring positive annotation overrides.
   *
   * @param idempotent annotation metadata (nullable)
   * @return effective TTL duration in seconds
   */
  public long resolveEffectiveTtlSeconds(final Idempotent idempotent) {
    if (Objects.isNull(idempotent)) {
      return resolveTtlSeconds();
    }
    if (idempotent.ttlSeconds() <= CommonConstant.ZERO_LONG) {
      return resolveTtlSeconds();
    }
    return idempotent.ttlSeconds();
  }

  /**
   * Extracts idempotency key string using the default configured header name.
   *
   * @return key string or null if absent
   */
  public String extractIdempotencyKey() {
    return extractIdempotencyKey(AopConstant.HEADER_IDEMPOTENCY_KEY);
  }

  /**
   * Extracts idempotency key string from current servlet HTTP request using target header name.
   *
   * @param headerName HTTP request header carrying the idempotency token
   * @return key string or null if absent
   */
  public String extractIdempotencyKey(final String headerName) {
    final DynamicHttpRequest request = SpringRuntimeBridge.getCurrentHttpRequest();
    if (Objects.isNull(request)) {
      return null;
    }
    return request.getHeader(headerName);
  }

  /**
   * Resolves configured default time-to-live duration in seconds.
   *
   * @return ttl duration in seconds
   */
  public long resolveTtlSeconds() {
    if (Objects.isNull(frameworkProperties)) {
      return AopConstant.DEFAULT_IDEMPOTENCY_TTL_SECONDS;
    }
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
    if (Objects.isNull(frameworkProperties)) {
      return false;
    }
    if (Objects.isNull(frameworkProperties.getAop())) {
      return false;
    }
    return frameworkProperties.getAop().isIdempotencyEnabled();
  }
}
