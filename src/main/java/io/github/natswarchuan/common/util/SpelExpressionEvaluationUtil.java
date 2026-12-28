package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.DiagnosticsFailFastConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.common.dto.ReflectionTypeResolutionDto;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.lock.constant.DistributedLockConstant;
import io.github.natswarchuan.module.lock.util.DistributedLockSpelCacheUtil;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Shared Pure Java utility evaluating read-only Spring Expression Language (SpEL) key expressions
 * with bounded AST and parser caching.
 *
 * <p>Eliminates duplicated SpEL reflection code across distributed locks and declarative rate
 * limiting with zero compile-time Spring Expression imports.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Slf4j
public final class SpelExpressionEvaluationUtil {

  private SpelExpressionEvaluationUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Enables or disables fail-fast exception throwing when {@code -parameters} metadata is absent. */
  public static void setFailFastMissingParameters(final boolean enabled) {
    ReflectionCacheConstant.SPEL_FAIL_FAST_MISSING_PARAMETERS.set(enabled);
  }

  /** Returns whether fail-fast missing {@code -parameters} enforcement is currently active. */
  public static boolean isFailFastMissingParameters() {
    return ReflectionCacheConstant.SPEL_FAIL_FAST_MISSING_PARAMETERS.get();
  }

  /**
   * Evaluates a SpEL key expression against method parameter bindings using cached read-only AST.
   *
   * @param rawKey SpEL key expression (e.g. {@code "#orderId"})
   * @param method target method declaring parameters
   * @param args runtime invocation arguments
   * @return evaluated string result, or {@code rawKey} on fallback
   */
  public static String evaluateKey(
      final String rawKey, final Method method, final Object[] args) {
    if (Objects.isNull(rawKey)) {
      return CommonConstant.EMPTY_STRING;
    }
    if (!rawKey.contains(CommonConstant.HASH_SYMBOL)) {
      return rawKey;
    }
    final String[] paramNames =
        resolveParameterNames(
            method, rawKey, ReflectionCacheConstant.SPEL_FAIL_FAST_MISSING_PARAMETERS.get());
    return evaluateSpelExpression(rawKey, paramNames, args);
  }

  /**
   * Resolves declared parameter names from a reflected method descriptor.
   *
   * @param method reflected method (may be {@code null})
   * @return parameter name array
   */
  public static String[] resolveParameterNames(final Method method) {
    return resolveParameterNames(method, CommonConstant.EMPTY_STRING, false);
  }

  /** Resolves parameter names and optionally fails fast when {@code -parameters} is missing. */
  public static String[] resolveParameterNames(
      final Method method, final String rawKey, final boolean failFast) {
    if (Objects.isNull(method)) {
      return new String[CommonConstant.ZERO];
    }
    final Parameter[] params = method.getParameters();
    final String[] names = new String[params.length];
    boolean missingNamesWarned = false;
    for (int i = CommonConstant.ZERO; i < params.length; i = i + CommonConstant.ONE) {
      if (!params[i].isNamePresent()) {
        assertFailFastParamName(method, rawKey, failFast);
        missingNamesWarned = warnMissingParamNameOnce(method, missingNamesWarned);
      }
      names[i] = params[i].getName();
    }
    return names;
  }

  /** Throws when fail-fast mode rejects missing {@code -parameters} metadata. */
  public static void assertFailFastParamName(
      final Method method, final String rawKey, final boolean failFast) {
    if (!failFast) {
      return;
    }
    throw new InvalidConfigurationException(
        DiagnosticsFailFastConstant.ERR_SPEL_MISSING_PARAMETERS,
        String.format(
            DiagnosticsFailFastConstant.MSG_SPEL_MISSING_PARAMETERS, method.getName(), rawKey));
  }

  /** Emits a single warning per method when parameter debug names are absent. */
  public static boolean warnMissingParamNameOnce(
      final Method method, final boolean alreadyWarned) {
    if (alreadyWarned) {
      return true;
    }
    log.warn(BridgeConstant.LOG_SPEL_MISSING_PARAM_NAMES, method.getName());
    return true;
  }

  /**
   * Evaluates a SpEL expression using bound parameter names and invocation arguments.
   *
   * @param rawKey SpEL expression string
   * @param paramNames parameter names array
   * @param args invocation arguments array
   * @return evaluated string value or {@code rawKey} fallback
   */
  public static String evaluateSpelExpression(
      final String rawKey, final String[] paramNames, final Object[] args) {
    try {
      final Object context = resolveOrCreateReadOnlyContext(paramNames, args);
      if (Objects.isNull(context)) {
        return rawKey;
      }
      final Object parsedExpression = resolveOrParseExpression(rawKey);
      final Class<?> evalContextClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_EVALUATION_CONTEXT);
      final Method getValueMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              parsedExpression.getClass(), CommonConstant.STR_GET_VALUE, evalContextClass);
      final Object evaluated = getValueMethod.invoke(parsedExpression, context);
      if (Objects.nonNull(evaluated)) {
        return evaluated.toString();
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_SP_EL_LOCK_KEY_EVALUATION_FALLBACK, ex.getMessage(), ex);
    }
    return rawKey;
  }

  /**
   * Resolves or lazily caches the host {@code SpelExpressionParser} instance.
   *
   * @return cached parser instance
   * @throws Exception if reflective instantiation fails
   */
  public static Object resolveOrCreateSpelParser() throws Exception {
    final Object existing =
        DistributedLockSpelCacheUtil.getParser(DistributedLockConstant.KEY_DEFAULT_PARSER);
    if (Objects.nonNull(existing)) {
      return existing;
    }
    final Class<?> parserClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SPEL_EXPRESSION_PARSER);
    final Object created = ReflectionMetadataCacheUtil.resolveConstructor(parserClass).newInstance();
    DistributedLockSpelCacheUtil.putParserIfAbsent(
        DistributedLockConstant.KEY_DEFAULT_PARSER, created);
    return created;
  }

  /**
   * Resolves a parsed SpEL expression AST from bounded cache or parses cleanly.
   *
   * @param rawKey raw SpEL expression
   * @return parsed Expression AST object
   * @throws Exception if parsing fails
   */
  public static Object resolveOrParseExpression(final String rawKey) throws Exception {
    final Object cached = DistributedLockSpelCacheUtil.getExpression(rawKey);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final Object parser = resolveOrCreateSpelParser();
    final Method parseMethod =
        ReflectionMetadataCacheUtil.resolveMethod(
            parser.getClass(), CommonConstant.STR_PARSE_EXPRESSION, String.class);
    final Object parsed = parseMethod.invoke(parser, rawKey);
    DistributedLockSpelCacheUtil.putExpressionIfBounded(rawKey, parsed);
    return parsed;
  }

  /**
   * Builds a read-only {@code SimpleEvaluationContext} bound with parameter variables.
   *
   * @param paramNames parameter names array
   * @param args invocation arguments array
   * @return bound EvaluationContext instance
   * @throws Exception if reflective construction fails
   */
  public static Object resolveOrCreateReadOnlyContext(
      final String[] paramNames, final Object[] args) throws Exception {
    final Class<?> contextClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SIMPLE_EVALUATION_CONTEXT);
    final Method builderFactory =
        ReflectionMetadataCacheUtil.resolveMethod(
            contextClass, BridgeConstant.METHOD_FOR_READ_ONLY_DATA_BINDING);
    final Object builder = builderFactory.invoke(null);
    final Method buildMethod =
        ReflectionMetadataCacheUtil.resolveMethod(builder.getClass(), BridgeConstant.METHOD_BUILD);
    final Object context = buildMethod.invoke(builder);
    final Method setVariableMethod =
        ReflectionMetadataCacheUtil.resolveMethod(
            contextClass, CommonConstant.STR_SET_VARIABLE, String.class, Object.class);
    bindContextVariables(
        ReflectionTypeResolutionDto.builder()
            .context(context)
            .setVariableMethod(setVariableMethod)
            .paramNames(paramNames)
            .args(args)
            .build());
    return context;
  }

  /**
   * Binds parameter names and values onto the evaluation context safely.
   *
   * @param ctx binding context holding evaluation context, setter method, names, and arguments
   * @throws Exception if binding fails
   */
  public static void bindContextVariables(final ReflectionTypeResolutionDto ctx)
      throws Exception {
    final String[] paramNames = ctx.getParamNames();
    final Object[] args = ctx.getArgs();
    if (Objects.isNull(paramNames)) {
      return;
    }
    if (Objects.isNull(args)) {
      return;
    }
    final int limit = Math.min(paramNames.length, args.length);
    for (int i = CommonConstant.ZERO; i < limit; i = i + CommonConstant.ONE) {
      ctx.getSetVariableMethod().invoke(ctx.getContext(), paramNames[i], args[i]);
    }
  }
}
