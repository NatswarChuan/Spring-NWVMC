package io.github.natswarchuan.module.idempotent.util;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.core.annotation.Idempotent;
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
}
