package io.github.natswarchuan.module.cache.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;

/**
 * Pure-Java reflective helper utilities supporting {@link TwoTierCacheProxyUtil} without
 * compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class TwoTierCacheReflectUtil {

  private TwoTierCacheReflectUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Wraps a resolved value into Spring's {@code SimpleValueWrapper} reflectively. */
  public static Object wrapSimpleValue(final Object value) {
    try {
      final Class<?> wrapper =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SIMPLE_VALUE_WRAPPER);
      if (Objects.isNull(wrapper)) {
        return null;
      }
      return ReflectionMetadataCacheUtil.resolveConstructor(wrapper, Object.class)
          .newInstance(value);
    } catch (final Exception ex) {
      return null;
    }
  }

  /** Reflectively calls {@code CacheManager#getCache(String)}. */
  public static Object invokeGetCache(final Object manager, final String regionName) {
    if (Objects.isNull(manager)) {
      return null;
    }
    try {
      return ReflectionMetadataCacheUtil.resolveMethod(
              manager.getClass(), BridgeConstant.STR_GET_CACHE, String.class)
          .invoke(manager, regionName);
    } catch (final Exception ex) {
      return null;
    }
  }

  /** Reads cache names collection from L1 manager safely. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static Collection<String> readCacheNames(final Object l1Manager) {
    if (Objects.isNull(l1Manager)) {
      return Collections.emptyList();
    }
    try {
      final Object res =
          ReflectionMetadataCacheUtil.resolveMethod(
                  l1Manager.getClass(), BridgeConstant.METHOD_GET_CACHE_NAMES)
              .invoke(l1Manager);
      if (res instanceof Collection<?> col) {
        return (Collection<String>) col;
      }
    } catch (final Exception ignored) {
      // Fallback below
    }
    return Collections.emptyList();
  }

  /** Returns {@code true} when proxy invocation supplies at least two arguments. */
  public static boolean isTwoArgInvocation(final Object[] args) {
    if (Objects.isNull(args)) {
      return false;
    }
    return args.length >= CommonConstant.TWO;
  }

  /** Extracts leading String argument safely from proxy args. */
  public static String extractFirstString(final Object[] args) {
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length < CommonConstant.ONE) {
      return null;
    }
    if (Objects.isNull(args[CommonConstant.ZERO])) {
      return null;
    }
    return String.valueOf(args[CommonConstant.ZERO]);
  }
}
