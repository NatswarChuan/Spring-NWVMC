package io.github.natswarchuan.module.lock.aspect;


import io.github.natswarchuan.common.constant.AspectOrderConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.SpelExpressionEvaluationUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.lock.annotation.DistributedLock;
import io.github.natswarchuan.module.lock.provider.DistributedLockProvider;
import java.lang.reflect.Method;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import jakarta.annotation.Priority;

/**
 * Aspect orchestrating declarative distributed lock acquisition around annotated methods.
 *
 * <p>Evaluates dynamic SpEL expressions against invocation arguments, acquires the mutex
 * within configured wait thresholds, and guarantees release in a {@code finally} block.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@Aspect
@AutoComponent
@Priority(AspectOrderConstant.ORDER_DISTRIBUTED_LOCK)
@RequiredArgsConstructor
public class DistributedLockAspect {

  private final DistributedLockProvider lockProvider;

  /**
   * Around advice intercepting methods marked with {@link DistributedLock}.
   *
   * @param joinPoint join point descriptor
   * @param distributedLock annotation instance
   * @return method execution result
   * @throws Throwable when underlying invocation fails
   */
  @Around("@annotation(distributedLock)")
  public Object coordinateDistributedLock(
      final ProceedingJoinPoint joinPoint,
      final DistributedLock distributedLock) throws Throwable {
    final String resolvedKey = resolveLockKey(joinPoint, distributedLock);
    final String ownerToken = io.github.natswarchuan.common.util.UuidUtil.generateUuidV7String();
    final io.github.natswarchuan.module.lock.dto.LockAcquireRequestDto request =
        io.github.natswarchuan.module.lock.dto.LockAcquireRequestDto.builder()
            .lockKey(resolvedKey)
            .ownerToken(ownerToken)
            .waitMs(distributedLock.waitTimeMs())
            .leaseMs(distributedLock.leaseTimeMs())
            .build();
    lockProvider.acquireLockWithToken(request);
    try {
      return joinPoint.proceed();
    } finally {
      lockProvider.releaseLockWithToken(resolvedKey, ownerToken);
    }
  }

  /**
   * Resolves the lock key, evaluating SpEL expressions if prefixed with '#' or containing SpEL symbols.
   *
   * @param joinPoint join point descriptor
   * @param annotation annotation instance
   * @return evaluated string lock key
   */
  public String resolveLockKey(final ProceedingJoinPoint joinPoint, final DistributedLock annotation) {
    final String rawKey = annotation.key().trim();
    if (rawKey.isEmpty()) {
      return joinPoint.getSignature().toShortString();
    }
    if (!rawKey.contains(CommonConstant.HASH_SYMBOL)) {
      return rawKey;
    }

    final MethodSignature signature = (MethodSignature) joinPoint.getSignature();
    final Method method = signature.getMethod();
    final Object[] args = joinPoint.getArgs();
    final String[] paramNames = resolveParameterNames(method);

    return evaluateSpelExpression(rawKey, paramNames, args);
  }

  /**
   * Resolves parameter names from method reflection via shared SpEL utility.
   *
   * @param method target method
   * @return array of parameter name strings
   */
  public String[] resolveParameterNames(final Method method) {
    return SpelExpressionEvaluationUtil.resolveParameterNames(method);
  }

  /**
   * Evaluates a SpEL expression against method arguments via shared read-only SpEL utility.
   *
   * @param rawKey raw SpEL expression string
   * @param paramNames parameter name array
   * @param args invocation argument array
   * @return evaluated string key or {@code rawKey} fallback
   */
  public String evaluateSpelExpression(
      final String rawKey,
      final String[] paramNames,
      final Object[] args) {
    return SpelExpressionEvaluationUtil.evaluateSpelExpression(rawKey, paramNames, args);
  }
}
