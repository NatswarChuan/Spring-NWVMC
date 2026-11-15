package io.github.natswarchuan.module.lock.aspect;


import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.lock.annotation.DistributedLock;
import io.github.natswarchuan.module.lock.constant.DistributedLockConstant;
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
      final Object context = resolveOrCreateReadOnlyContext(paramNames, args);
      if (Objects.isNull(context)) {
        return rawKey;
      }
      final Object parsedExpression = resolveOrParseExpression(rawKey);
      final Class<?> evalContextClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_EVALUATION_CONTEXT);
      final Method getValueMethod = ReflectionMetadataCacheUtil.resolveMethod(
          parsedExpression.getClass(), CommonConstant.STR_GET_VALUE, evalContextClass);
      final Object evaluated = getValueMethod.invoke(parsedExpression, context);
      if (Objects.nonNull(evaluated)) {
        return evaluated.toString();
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_SP_EL_LOCK_KEY_EVALUATION_FALLBACK, ex.getMessage());
    }
    return rawKey;
  }

  /**
   * Resolves or lazily caches the host SpelExpressionParser instance.
   *
   * @return cached parser instance
   * @throws Exception if reflective instantiation fails
   */
  public Object resolveOrCreateSpelParser() throws Exception {
    final Object existing =
        DistributedLockConstant.SPEL_PARSER_CACHE.get(DistributedLockConstant.KEY_DEFAULT_PARSER);
    if (Objects.nonNull(existing)) {
      return existing;
    }
    final Class<?> parserClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SPEL_EXPRESSION_PARSER);
    final Object created = ReflectionMetadataCacheUtil.resolveConstructor(parserClass).newInstance();
    DistributedLockConstant.SPEL_PARSER_CACHE.putIfAbsent(
        DistributedLockConstant.KEY_DEFAULT_PARSER, created);
    return created;
  }

  /**
   * Resolves a parsed SpEL expression AST from bounded cache or compiles it cleanly.
   *
   * @param rawKey SpEL expression key
   * @return compiled Expression instance
   * @throws Exception if parsing fails
   */
  public Object resolveOrParseExpression(final String rawKey) throws Exception {
    final Object cached = DistributedLockConstant.SPEL_EXPRESSION_CACHE.get(rawKey);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final Object parser = resolveOrCreateSpelParser();
    final Method parseMethod = ReflectionMetadataCacheUtil.resolveMethod(
        parser.getClass(), CommonConstant.STR_PARSE_EXPRESSION, String.class);
    final Object parsed = parseMethod.invoke(parser, rawKey);
    if (DistributedLockConstant.SPEL_EXPRESSION_CACHE.size()
        < DistributedLockConstant.MAX_SPEL_CACHE_SIZE) {
      DistributedLockConstant.SPEL_EXPRESSION_CACHE.putIfAbsent(rawKey, parsed);
    }
    return parsed;
  }

  /**
   * Creates a restricted read-only SimpleEvaluationContext bound with method parameter variables.
   *
   * @param paramNames method parameter names
   * @param args invocation arguments
   * @return bound EvaluationContext instance
   * @throws Exception if reflective construction fails
   */
  public Object resolveOrCreateReadOnlyContext(final String[] paramNames, final Object[] args)
      throws Exception {
    final Class<?> contextClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SIMPLE_EVALUATION_CONTEXT);
    final Method builderFactory = ReflectionMetadataCacheUtil.resolveMethod(
        contextClass, BridgeConstant.METHOD_FOR_READ_ONLY_DATA_BINDING);
    final Object builder = builderFactory.invoke(null);
    final Method buildMethod =
        ReflectionMetadataCacheUtil.resolveMethod(builder.getClass(), BridgeConstant.METHOD_BUILD);
    final Object context = buildMethod.invoke(builder);
    final Method setVariableMethod = ReflectionMetadataCacheUtil.resolveMethod(
        contextClass, CommonConstant.STR_SET_VARIABLE, String.class, Object.class);
    bindContextVariables(context, setVariableMethod, paramNames, args);
    return context;
  }

  /**
   * Safely binds parameter variables onto the evaluation context within argument bounds.
   *
   * @param context target EvaluationContext
   * @param setVariableMethod cached setVariable Method
   * @param paramNames parameter names array
   * @param args runtime argument array
   * @throws Exception if variable binding fails
   */
  public void bindContextVariables(
      final Object context,
      final Method setVariableMethod,
      final String[] paramNames,
      final Object[] args) throws Exception {
    if (Objects.isNull(paramNames)) {
      return;
    }
    if (Objects.isNull(args)) {
      return;
    }
    final int limit = Math.min(paramNames.length, args.length);
    for (int i = CommonConstant.ZERO; i < limit; i = i + CommonConstant.ONE) {
      setVariableMethod.invoke(context, paramNames[i], args[i]);
    }
  }
}
