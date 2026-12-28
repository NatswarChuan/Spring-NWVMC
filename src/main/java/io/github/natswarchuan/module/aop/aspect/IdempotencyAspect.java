package io.github.natswarchuan.module.aop.aspect;


import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.AspectOrderConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.Idempotent;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.exception.ConflictBusinessException;
import io.github.natswarchuan.module.idempotent.helper.IdempotencyManagerHelper;
import io.github.natswarchuan.module.idempotent.provider.IdempotencyStoreProvider;
import io.github.natswarchuan.module.idempotent.util.IdempotencyAspectUtil;
import io.github.natswarchuan.module.idempotent.util.IdempotencyKeyResolutionUtil;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import jakarta.annotation.Priority;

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
@Priority(AspectOrderConstant.ORDER_IDEMPOTENCY)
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
    final Idempotent effective = IdempotencyAspectUtil.resolveEffectiveIdempotent(joinPoint);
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
    final String headerName = IdempotencyAspectUtil.resolveHeaderName(idempotent);
    final String key = extractIdempotencyKey(headerName);
    if (Objects.isNull(key)) {
      return joinPoint.proceed();
    }
    if (key.isBlank()) {
      return joinPoint.proceed();
    }
    final long effectiveTtl = resolveEffectiveTtlSeconds(idempotent);
    final String scopedKey =
        IdempotencyKeyResolutionUtil.buildScopedKey(
            IdempotencyAspectUtil.resolveJoinPointScope(joinPoint), key);
    final String claimToken = checkAndRegisterKeyWithToken(scopedKey, effectiveTtl, headerName);
    try {
      final Object result = joinPoint.proceed();
      markKeyCompletedWithToken(scopedKey, effectiveTtl, claimToken);
      return result;
    } catch (final Throwable throwable) {
      removeKeyOnFailureWithToken(scopedKey, claimToken);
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
   * processing token with explicit TTL duration returning the exclusive UUIDv7 claim token.
   *
   * @param key idempotency key token
   * @param ttlSeconds configured time-to-live duration in seconds
   * @return exclusive UUIDv7 fencing token bound to this in-flight execution
   * @throws ConflictBusinessException if key is in-flight or within TTL window
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_DEPRECATION)
  public String checkAndRegisterKeyWithToken(final String key, final long ttlSeconds) {
    return checkAndRegisterKeyWithToken(key, ttlSeconds, AopConstant.HEADER_IDEMPOTENCY_KEY);
  }

  /**
   * Validates key existence with explicit header name for actionable 409 conflict messages.
   *
   * @param key idempotency key token
   * @param ttlSeconds configured TTL duration in seconds
   * @param headerName active idempotency HTTP header name
   * @return exclusive UUIDv7 fencing token bound to this execution
   */
  public String checkAndRegisterKeyWithToken(
      final String key, final long ttlSeconds, final String headerName) {
    log.debug(LogConstant.START_METHOD_WITH_PARAM, AopConstant.OP_IDEMPOTENCY, key);
    final String claimToken;
    try {
      claimToken = idempotencyStoreProvider.claimInFlightKeyWithToken(key, ttlSeconds);
    } catch (final ConflictBusinessException ex) {
      throw IdempotencyAspectUtil.rethrowWithHeaderName(ex, headerName);
    }
    if (Objects.isNull(claimToken)) {
      throw new ConflictBusinessException(
          ErrorConstant.ERR_IDEMPOTENCY_CONFLICT,
          headerName,
          AopConstant.MSG_IDEMPOTENCY_CONFLICT);
    }
    log.debug(LogConstant.FINISH_METHOD, AopConstant.OP_IDEMPOTENCY);
    return claimToken;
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
    checkAndRegisterKeyWithToken(key, ttlSeconds);
  }

  /**
   * Marks in-flight request completed and updates timestamp using default TTL window tracking.
   *
   * @param key idempotency key token
   */
  public void markKeyCompleted(final String key) {
    markKeyCompletedWithToken(key, resolveTtlSeconds(), null);
  }

  /**
   * Marks in-flight request completed using explicit effective TTL duration.
   *
   * @param key idempotency key token
   * @param ttlSeconds configured TTL duration in seconds
   */
  public void markKeyCompleted(final String key, final long ttlSeconds) {
    markKeyCompletedWithToken(key, ttlSeconds, null);
  }

  /**
   * Marks in-flight request completed only if owned by {@code claimToken}.
   *
   * @param key idempotency key token
   * @param ttlSeconds configured TTL duration in seconds
   * @param claimToken exclusive UUIDv7 claim token (nullable for legacy unfenced calls)
   */
  public void markKeyCompletedWithToken(
      final String key, final long ttlSeconds, final String claimToken) {
    if (Objects.isNull(key)) {
      return;
    }
    long effectiveTtl = ttlSeconds;
    if (effectiveTtl <= CommonConstant.ZERO_LONG) {
      effectiveTtl = resolveTtlSeconds();
    }
    idempotencyStoreProvider.markInFlightKeyCompletedWithToken(key, effectiveTtl, claimToken);
  }

  /**
   * Cleans up token if underlying processing failed, allowing retry.
   *
   * @param key idempotency key token
   */
  public void removeKeyOnFailure(final String key) {
    removeKeyOnFailureWithToken(key, null);
  }

  /** Cleans up token on failure when matching {@code claimToken} owns the active slot. */
  public void removeKeyOnFailureWithToken(final String key, final String claimToken) {
    if (Objects.nonNull(key)) {
      idempotencyStoreProvider.removeInFlightKeyOnFailureWithToken(key, claimToken);
    }
  }

  /** Resolves effective {@link Idempotent} metadata with method precedence. */
  public Idempotent resolveEffectiveIdempotent(final ProceedingJoinPoint joinPoint) {
    return IdempotencyAspectUtil.resolveEffectiveIdempotent(joinPoint);
  }

  /** Resolves HTTP header name from {@link Idempotent} or framework default header. */
  public String resolveHeaderName(final Idempotent idempotent) {
    return IdempotencyAspectUtil.resolveHeaderName(idempotent);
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
  @SuppressWarnings(CommonConstant.SUPPRESS_DEPRECATION)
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
    return IdempotencyKeyResolutionUtil.extractIdempotencyKey(request, headerName);
  }

  /** Resolves configured default time-to-live duration in seconds. */
  public long resolveTtlSeconds() {
    return IdempotencyAspectUtil.resolveTtlSeconds(frameworkProperties);
  }

  /** Checks whether idempotency key enforcement is active for the current properties. */
  public boolean isIdempotencyActive() {
    return IdempotencyAspectUtil.isIdempotencyActive(frameworkProperties);
  }
}
