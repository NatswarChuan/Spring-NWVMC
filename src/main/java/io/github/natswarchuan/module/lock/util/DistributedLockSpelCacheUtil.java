package io.github.natswarchuan.module.lock.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.lock.constant.DistributedLockConstant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Pure utility encapsulating bounded mutable SpEL parser and expression caches outside {@link
 * DistributedLockConstant} so constant classes hold only immutable constants.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
public final class DistributedLockSpelCacheUtil {

  private static ConcurrentMap<String, Object> parserCache = new ConcurrentHashMap<>();
  private static ConcurrentMap<String, Object> expressionCache = new ConcurrentHashMap<>();

  private DistributedLockSpelCacheUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Returns the cached SpEL parser instance for {@code cacheKey}, or {@code null}. */
  public static Object getParser(final String cacheKey) {
    return parserCache.get(cacheKey);
  }

  /** Caches the SpEL parser instance when absent for {@code cacheKey}. */
  public static void putParserIfAbsent(final String cacheKey, final Object parser) {
    parserCache.putIfAbsent(cacheKey, parser);
  }

  /** Returns a cached parsed SpEL expression AST for {@code rawKey}, or {@code null}. */
  public static Object getExpression(final String rawKey) {
    return expressionCache.get(rawKey);
  }

  /** Caches a parsed SpEL expression AST when the bounded ceiling has not been exceeded. */
  public static void putExpressionIfBounded(final String rawKey, final Object parsed) {
    if (expressionCache.size() < DistributedLockConstant.MAX_SPEL_CACHE_SIZE) {
      expressionCache.putIfAbsent(rawKey, parsed);
    }
  }
}
