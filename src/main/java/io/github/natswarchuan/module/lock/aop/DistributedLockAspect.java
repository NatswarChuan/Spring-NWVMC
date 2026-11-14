package io.github.natswarchuan.module.lock.aop;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.lock.annotation.DistributedLock;
import io.github.natswarchuan.module.lock.helper.DistributedLockManagerHelper;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;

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
@RequiredArgsConstructor
public class DistributedLockAspect {

  private final DistributedLockManagerHelper lockManagerHelper;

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
    lockManagerHelper.acquireLock(resolvedKey, distributedLock.waitTimeMs(), distributedLock.leaseTimeMs());
    try {
      return joinPoint.proceed();
    } finally {
      lockManagerHelper.releaseLock(resolvedKey);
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
    if (!rawKey.contains("#")) {
      return rawKey;
    }

    final MethodSignature signature = (MethodSignature) joinPoint.getSignature();
    final Method method = signature.getMethod();
    final Object[] args = joinPoint.getArgs();
    final String[] paramNames = resolveParameterNames(method);

    return evaluateSpelExpression(rawKey, paramNames, args);
  }

  /**
   * Resolves parameter names from method reflection.
   *
   * @param method target method
   * @return array of parameter name strings
   */
  public String[] resolveParameterNames(final Method method) {
    if (Objects.isNull(method)) {
      return new String[0];
    }
    final Parameter[] params = method.getParameters();
    final String[] names = new String[params.length];
    for (int i = 0; i < params.length; i = i + 1) {
      names[i] = params[i].getName();
    }
    return names;
  }

  /**
   * Evaluates SpEL expression against method arguments dynamically via reflection.
   *
   * @param rawKey raw SpEL expression string
   * @param paramNames parameter name array
   * @param args invocation argument array
   * @return evaluated string key or rawKey fallback
   */
  public String evaluateSpelExpression(
      final String rawKey,
      final String[] paramNames,
      final Object[] args) {
    try {
      final Class<?> parserClass = Class.forName(BridgeConstant.CLASS_SPEL_EXPRESSION_PARSER);
      final Object parser = parserClass.getConstructor().newInstance();
      final Class<?> contextClass = Class.forName(BridgeConstant.CLASS_STANDARD_EVALUATION_CONTEXT);
      final Object context = contextClass.getConstructor().newInstance();
      final Method setVariableMethod = contextClass.getMethod("setVariable", String.class, Object.class);

      if (Objects.nonNull(paramNames)) {
        for (int i = 0; i < paramNames.length; i = i + 1) {
          setVariableMethod.invoke(context, paramNames[i], args[i]);
        }
      }

      final Method parseMethod = parserClass.getMethod("parseExpression", String.class);
      final Object parsedExpression = parseMethod.invoke(parser, rawKey);
      final Class<?> evalContextClass = Class.forName(BridgeConstant.CLASS_EVALUATION_CONTEXT);
      final Method getValueMethod = parsedExpression.getClass().getMethod("getValue", evalContextClass);
      final Object evaluated = getValueMethod.invoke(parsedExpression, context);
      if (Objects.nonNull(evaluated)) {
        return evaluated.toString();
      }
    } catch (final Exception ex) {
      log.debug("SpEL lock key evaluation fallback: {}", ex.getMessage());
    }
    return rawKey;
  }
}
