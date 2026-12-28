package io.github.natswarchuan.module.idempotent.util;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.core.annotation.Idempotent;
import io.github.natswarchuan.exception.ConflictBusinessException;
import java.util.Objects;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.reflect.MethodSignature;

/**
 * Pure Java stateless utility resolving AOP join-point scope labels and {@link Idempotent}
 * metadata for {@link io.github.natswarchuan.module.aop.aspect.IdempotencyAspect}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public final class IdempotencyAspectUtil {

  private IdempotencyAspectUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Builds a deterministic operation scope string from an intercepted AOP join point.
   *
   * @param joinPoint intercepted AOP join point
   * @return class#method scope identifier or default scope
   */
  public static String resolveJoinPointScope(final ProceedingJoinPoint joinPoint) {
    if (Objects.isNull(joinPoint)) {
      return AopConstant.DEFAULT_OPERATION_SCOPE;
    }
    final Signature signature = joinPoint.getSignature();
    if (Objects.isNull(signature)) {
      return AopConstant.DEFAULT_OPERATION_SCOPE;
    }
    return signature.getDeclaringTypeName()
        + CommonConstant.HASH_SYMBOL
        + signature.getName();
  }

  /**
   * Resolves effective {@link Idempotent} metadata with method precedence over declaring target.
   *
   * @param joinPoint intercepted AOP join point
   * @return resolved {@link Idempotent} annotation or {@code null}
   */
  public static Idempotent resolveEffectiveIdempotent(final ProceedingJoinPoint joinPoint) {
    if (Objects.isNull(joinPoint)) {
      return null;
    }
    final Idempotent onMethod = resolveMethodLevelIdempotent(joinPoint);
    if (Objects.nonNull(onMethod)) {
      return onMethod;
    }
    final Object target = joinPoint.getTarget();
    if (Objects.isNull(target)) {
      return null;
    }
    return AnnotationReflectionUtil.findAnnotation(target.getClass(), Idempotent.class);
  }

  /**
   * Resolves method-level {@link Idempotent} metadata when join point carries a method signature.
   *
   * @param joinPoint intercepted AOP join point
   * @return method-level {@link Idempotent} or {@code null}
   */
  public static Idempotent resolveMethodLevelIdempotent(final ProceedingJoinPoint joinPoint) {
    final Signature signature = joinPoint.getSignature();
    if (!(signature instanceof MethodSignature methodSignature)) {
      return null;
    }
    return AnnotationReflectionUtil.findAnnotation(methodSignature.getMethod(), Idempotent.class);
  }

  /**
   * Resolves HTTP header name from {@link Idempotent} or framework default header.
   *
   * @param idempotent annotation metadata (nullable)
   * @return HTTP header name containing the idempotency token
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_DEPRECATION)
  public static String resolveHeaderName(final Idempotent idempotent) {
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

  /** Resolves configured default TTL duration in seconds from properties. */
  public static long resolveTtlSeconds(
      final io.github.natswarchuan.config.properties.ControllerToApiProperties props) {
    if (Objects.isNull(props)) {
      return AopConstant.DEFAULT_IDEMPOTENCY_TTL_SECONDS;
    }
    if (Objects.isNull(props.getAop())) {
      return AopConstant.DEFAULT_IDEMPOTENCY_TTL_SECONDS;
    }
    return props.getAop().getIdempotencyTtlSeconds();
  }

  /** Checks whether idempotency enforcement is active globally. */
  public static boolean isIdempotencyActive(
      final io.github.natswarchuan.config.properties.ControllerToApiProperties props) {
    if (Objects.isNull(props)) {
      return false;
    }
    if (Objects.isNull(props.getAop())) {
      return false;
    }
    return props.getAop().isIdempotencyEnabled();
  }

  /**
   * Re-wraps a conflict exception with the active dynamic idempotency HTTP header name while
   * keeping {@link io.github.natswarchuan.module.idempotent.provider.IdempotencyStoreProvider}
   * binary-compatible.
   *
   * @param ex conflict exception thrown by the store provider
   * @param headerName active HTTP header name carrying the idempotency token
   * @return original exception or replacement carrying {@code headerName}
   */
  public static ConflictBusinessException rethrowWithHeaderName(
      final ConflictBusinessException ex, final String headerName) {
    if (Objects.isNull(headerName)) {
      return ex;
    }
    if (headerName.isBlank()) {
      return ex;
    }
    if (Objects.equals(ex.getConflictField(), headerName)) {
      return ex;
    }
    return new ConflictBusinessException(ex.getErrorCode(), headerName, ex.getMessage());
  }
}
