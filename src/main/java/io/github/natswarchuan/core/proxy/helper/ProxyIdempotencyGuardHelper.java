package io.github.natswarchuan.core.proxy.helper;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.Idempotent;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.module.aop.aspect.IdempotencyAspect;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java guard helper enforcing declarative {@link Idempotent} semantics inside Java Dynamic
 * Proxy controller invocations where interface proxies bypass Spring AspectJ CGLIB proxies.
 *
 * @author NatswarChuan
 * @version 0.0.3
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
    final String headerName = idempotencyAspect.resolveHeaderName(effective);
    final String key = idempotencyAspect.extractIdempotencyKey(headerName);
    if (Objects.isNull(key)) {
      return null;
    }
    if (key.isBlank()) {
      return null;
    }
    log.debug(LogConstant.START_METHOD_WITH_PARAM, AopConstant.OP_PROXY_IDEMPOTENCY, key);
    final long ttlSeconds = idempotencyAspect.resolveEffectiveTtlSeconds(effective);
    idempotencyAspect.checkAndRegisterKey(key, ttlSeconds);
    log.debug(LogConstant.FINISH_METHOD_WITH_RESULT, AopConstant.OP_PROXY_IDEMPOTENCY, key);
    return key;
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
    if (Objects.nonNull(method)) {
      final Idempotent onMethod =
          AnnotationReflectionUtil.findAnnotation(method, Idempotent.class);
      if (Objects.nonNull(onMethod)) {
        return onMethod;
      }
      if (ControllerProxyObjectUtil.isReadMethod(method.getName())) {
        return null;
      }
    }
    if (Objects.nonNull(controllerInterface)) {
      final Idempotent onInterface =
          AnnotationReflectionUtil.findAnnotation(controllerInterface, Idempotent.class);
      if (Objects.nonNull(onInterface)) {
        return onInterface;
      }
    }
    if (Objects.nonNull(entityClass)) {
      return AnnotationReflectionUtil.findAnnotation(entityClass, Idempotent.class);
    }
    return null;
  }

  /**
   * Marks a guarded idempotent proxy execution as completed so subsequent retries are deduplicated.
   *
   * @param key active idempotency key token (nullable)
   */
  public void completeSafely(final String key) {
    if (Objects.nonNull(idempotencyAspect)) {
      idempotencyAspect.markKeyCompleted(key);
    }
  }

  /**
   * Releases an in-flight idempotency key lock on invocation failure to allow safe client retries.
   *
   * @param key active idempotency key token (nullable)
   */
  public void releaseSafely(final String key) {
    if (Objects.nonNull(idempotencyAspect)) {
      idempotencyAspect.removeKeyOnFailure(key);
    }
  }
}
