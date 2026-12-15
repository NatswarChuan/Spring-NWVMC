package io.github.natswarchuan.core.proxy.helper;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.Idempotent;
import io.github.natswarchuan.core.proxy.dto.IdempotencyGuardTokenDto;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.module.aop.aspect.IdempotencyAspect;
import io.github.natswarchuan.module.idempotent.util.IdempotencyAspectUtil;
import io.github.natswarchuan.module.idempotent.util.IdempotencyKeyResolutionUtil;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java guard helper enforcing declarative {@link Idempotent} semantics inside Java Dynamic
 * Proxy controller invocations where interface proxies bypass Spring AspectJ CGLIB proxies.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-11-15
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class ProxyIdempotencyGuardHelper {

  private final IdempotencyAspect idempotencyAspect;

  /**
   * Resolves effective {@link Idempotent} metadata and acquires the in-flight key lock if active.
   *
   * @param controllerInterface dynamic controller interface class
   * @param entityClass managed domain entity class
   * @param method invoked proxy method descriptor
   * @return acquired idempotency key token, or {@code null} when bypassed or header absent
   */
  public String beginIfRequired(
      final Class<?> controllerInterface, final Class<?> entityClass, final Method method) {
    final IdempotencyGuardTokenDto token =
        acquireGuardToken(controllerInterface, entityClass, method);
    if (Objects.isNull(token)) {
      return null;
    }
    return token.getKey();
  }

  /**
   * Resolves effective {@link Idempotent} metadata, claims a tenant- and endpoint-scoped in-flight
   * lock, and returns both the scoped key and resolved TTL duration.
   *
   * @param controllerInterface dynamic controller interface class
   * @param entityClass managed domain entity class
   * @param method invoked proxy method descriptor
   * @return acquired {@link IdempotencyGuardTokenDto}, or {@code null} when bypassed or absent
   */
  public IdempotencyGuardTokenDto acquireGuardToken(
      final Class<?> controllerInterface, final Class<?> entityClass, final Method method) {
    if (Objects.isNull(idempotencyAspect)) {
      return null;
    }
    if (!idempotencyAspect.isIdempotencyActive()) {
      return null;
    }
    final Idempotent effective =
        resolveEffectiveAnnotation(controllerInterface, entityClass, method);
    if (Objects.isNull(effective)) {
      return null;
    }
    final String headerName = IdempotencyAspectUtil.resolveHeaderName(effective);
    final String rawKey = idempotencyAspect.extractIdempotencyKey(headerName);
    if (Objects.isNull(rawKey)) {
      return null;
    }
    if (rawKey.isBlank()) {
      return null;
    }
    final String scopedKey =
        IdempotencyKeyResolutionUtil.buildScopedKey(
            buildMethodScope(controllerInterface, method), rawKey);
    log.debug(LogConstant.START_METHOD_WITH_PARAM, AopConstant.OP_PROXY_IDEMPOTENCY, scopedKey);
    final long ttlSeconds = idempotencyAspect.resolveEffectiveTtlSeconds(effective);
    final String claimToken = idempotencyAspect.checkAndRegisterKeyWithToken(scopedKey, ttlSeconds);
    log.debug(LogConstant.FINISH_METHOD_WITH_RESULT, AopConstant.OP_PROXY_IDEMPOTENCY, scopedKey);
    return IdempotencyGuardTokenDto.builder()
        .key(scopedKey)
        .ttlSeconds(ttlSeconds)
        .claimToken(claimToken)
        .build();
  }

  /**
   * Builds deterministic endpoint scope string for proxy idempotency keys.
   *
   * @param controllerInterface controller interface class
   * @param method invoked proxy method descriptor
   * @return scoped prefix string
   */
  public String buildMethodScope(final Class<?> controllerInterface, final Method method) {
    String ifaceName = AopConstant.DEFAULT_OPERATION_SCOPE;
    if (Objects.nonNull(controllerInterface)) {
      ifaceName = controllerInterface.getSimpleName();
    }
    if (Objects.isNull(method)) {
      return ifaceName;
    }
    return ifaceName + CommonConstant.HASH_SYMBOL + method.getName();
  }

  /**
   * Resolves {@link Idempotent} metadata checking method, controller interface, and entity class.
   *
   * <p>Safe read methods skip interface/entity-level {@code @Idempotent} unless explicitly placed
   * directly on the read method.
   *
   * @param controllerInterface dynamic controller interface
   * @param entityClass managed domain entity class
   * @param method invoked proxy method
   * @return resolved {@link Idempotent} annotation or {@code null}
   */
  public Idempotent resolveEffectiveAnnotation(
      final Class<?> controllerInterface, final Class<?> entityClass, final Method method) {
    final Idempotent onMethod = resolveMethodIdempotent(method);
    if (Objects.nonNull(onMethod)) {
      return onMethod;
    }
    if (isReadOnlyProxyMethod(method)) {
      return null;
    }
    final Idempotent onInterface = resolveInterfaceIdempotent(controllerInterface);
    if (Objects.nonNull(onInterface)) {
      return onInterface;
    }
    if (Objects.nonNull(entityClass)) {
      return AnnotationReflectionUtil.findAnnotation(entityClass, Idempotent.class);
    }
    return null;
  }

  /**
   * Extracts method-level {@link Idempotent} annotation safely.
   *
   * @param method invoked proxy method descriptor
   * @return method-level {@link Idempotent} or {@code null}
   */
  public Idempotent resolveMethodIdempotent(final Method method) {
    if (Objects.isNull(method)) {
      return null;
    }
    return AnnotationReflectionUtil.findAnnotation(method, Idempotent.class);
  }

  /**
   * Checks whether {@code method} belongs to the safe read-only proxy operation family.
   *
   * @param method invoked proxy method descriptor
   * @return {@code true} when non-null method is read-only
   */
  public boolean isReadOnlyProxyMethod(final Method method) {
    if (Objects.isNull(method)) {
      return false;
    }
    return ControllerProxyObjectUtil.isReadMethod(method.getName());
  }

  /**
   * Extracts interface-level {@link Idempotent} annotation safely.
   *
   * @param controllerInterface dynamic controller interface
   * @return interface-level {@link Idempotent} or {@code null}
   */
  public Idempotent resolveInterfaceIdempotent(final Class<?> controllerInterface) {
    if (Objects.isNull(controllerInterface)) {
      return null;
    }
    return AnnotationReflectionUtil.findAnnotation(controllerInterface, Idempotent.class);
  }

  /**
   * Marks a guarded idempotent proxy execution as completed using default TTL duration.
   *
   * @param key active idempotency key token (nullable)
   */
  public void completeSafely(final String key) {
    if (Objects.nonNull(idempotencyAspect)) {
      idempotencyAspect.markKeyCompleted(key);
    }
  }

  /**
   * Marks a guarded idempotent proxy execution as completed preserving its resolved TTL duration.
   *
   * @param key active idempotency key token (nullable)
   * @param ttlSeconds resolved TTL seconds from annotation or framework defaults
   */
  public void completeSafely(final String key, final long ttlSeconds) {
    completeSafely(key, ttlSeconds, null);
  }

  /**
   * Marks a guarded idempotent proxy execution as completed preserving TTL and fencing token.
   *
   * @param key active idempotency key token (nullable)
   * @param ttlSeconds resolved TTL seconds from annotation or framework defaults
   * @param claimToken exclusive UUIDv7 fencing token (nullable)
   */
  public void completeSafely(
      final String key, final long ttlSeconds, final String claimToken) {
    if (Objects.nonNull(idempotencyAspect)) {
      idempotencyAspect.markKeyCompletedWithToken(key, ttlSeconds, claimToken);
    }
  }

  /**
   * Releases an in-flight idempotency key lock on invocation failure to allow safe client retries.
   *
   * @param key active idempotency key token (nullable)
   */
  public void releaseSafely(final String key) {
    releaseSafely(key, null);
  }

  /**
   * Releases an in-flight idempotency key lock on failure only when matching {@code claimToken}.
   *
   * @param key active idempotency key token (nullable)
   * @param claimToken exclusive UUIDv7 fencing token (nullable)
   */
  public void releaseSafely(final String key, final String claimToken) {
    if (Objects.nonNull(idempotencyAspect)) {
      idempotencyAspect.removeKeyOnFailureWithToken(key, claimToken);
    }
  }
}
