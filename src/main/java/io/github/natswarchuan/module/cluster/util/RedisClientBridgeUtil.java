package io.github.natswarchuan.module.cluster.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ClusterProperties;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure-Java reflective bridge executing atomic Lua scripts and basic string/list commands against
 * an optional Spring {@code StringRedisTemplate} bean (zero compile-time Redis imports).
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@Slf4j
public final class RedisClientBridgeUtil {

  private RedisClientBridgeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Lazily resolves and caches {@code StringRedisTemplate} from {@link RuntimeContext}. */
  public static Object resolveTemplate(
      final AtomicReference<Object> cachedTemplate, final RuntimeContext frameworkContext) {
    final Object existing = cachedTemplate.get();
    if (Objects.nonNull(existing)) {
      return existing;
    }
    if (Objects.isNull(frameworkContext)) {
      return null;
    }
    final Class<?> templateType =
        ReflectionMetadataCacheUtil.resolveClass(ClusterConstant.CLASS_STRING_REDIS_TEMPLATE);
    if (Objects.isNull(templateType)) {
      return null;
    }
    try {
      final Object resolved = frameworkContext.getBean(templateType);
      if (Objects.nonNull(resolved)) {
        cachedTemplate.compareAndSet(null, resolved);
      }
      return cachedTemplate.get();
    } catch (final Exception ex) {
      return null;
    }
  }

  /** Resolves configured Redis key prefix safely from bound framework properties. */
  public static String resolveKeyPrefix(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return ClusterConstant.DEFAULT_KEY_PREFIX;
    }
    final ClusterProperties cluster = properties.getCluster();
    if (Objects.isNull(cluster)) {
      return ClusterConstant.DEFAULT_KEY_PREFIX;
    }
    return Objects.requireNonNullElse(cluster.getKeyPrefix(), ClusterConstant.DEFAULT_KEY_PREFIX);
  }

  /** Resolves configured Redis Pub/Sub channel prefix safely from bound framework properties. */
  public static String resolvePubSubPrefix(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return ClusterConstant.DEFAULT_PUBSUB_CHANNEL_PREFIX;
    }
    final ClusterProperties cluster = properties.getCluster();
    if (Objects.isNull(cluster)) {
      return ClusterConstant.DEFAULT_PUBSUB_CHANNEL_PREFIX;
    }
    return Objects.requireNonNullElse(
        cluster.getPubsubChannelPrefix(), ClusterConstant.DEFAULT_PUBSUB_CHANNEL_PREFIX);
  }

  /** Resolves the public Redis operations interface when available for JPMS-safe reflection. */
  public static Class<?> resolveOpsTargetType(final Object ops, final String interfaceClassName) {
    final Class<?> iface = ReflectionMetadataCacheUtil.resolveClass(interfaceClassName);
    if (Objects.nonNull(iface)) {
      if (iface.isInstance(ops)) {
        return iface;
      }
    }
    return ops.getClass();
  }

  /** Executes a Lua script returning a {@code Long} result, or {@code null} on failure. */
  public static Long executeLongScript(
      final Object template, final String scriptText, final List<String> keys, final Object[] args) {
    if (Objects.isNull(template)) {
      log.warn(ClusterConstant.LOG_WARN_REDIS_TEMPLATE_UNAVAILABLE);
      return null;
    }
    try {
      final Class<?> scriptClass =
          ReflectionMetadataCacheUtil.resolveClass(ClusterConstant.CLASS_DEFAULT_REDIS_SCRIPT);
      final Class<?> ifaceClass =
          ReflectionMetadataCacheUtil.resolveClass(ClusterConstant.CLASS_REDIS_SCRIPT);
      if (Objects.isNull(scriptClass)) {
        log.warn(ClusterConstant.LOG_WARN_REDIS_TEMPLATE_UNAVAILABLE);
        return null;
      }
      final Constructor<?> ctor =
          ReflectionMetadataCacheUtil.resolveConstructor(scriptClass, String.class, Class.class);
      final Object script = ctor.newInstance(scriptText, Long.class);
      final Method exec =
          ReflectionMetadataCacheUtil.resolveMethod(
              template.getClass(),
              ClusterConstant.METHOD_EXECUTE,
              ifaceClass,
              List.class,
              Object[].class);
      final Object result = exec.invoke(template, script, keys, args);
      if (result instanceof Long num) {
        return num;
      }
      log.warn(ClusterConstant.LOG_WARN_REDIS_SCRIPT_FAILED, result);
      return null;
    } catch (final Exception ex) {
      log.warn(ClusterConstant.LOG_WARN_REDIS_SCRIPT_FAILED, ex.getMessage());
      return null;
    }
  }

  /** Reads a string value from Redis via {@code opsForValue().get(key)}. */
  public static String getString(final Object template, final String key) {
    if (Objects.isNull(template)) {
      return null;
    }
    try {
      final Object ops =
          ReflectionMetadataCacheUtil.resolveMethod(
                  template.getClass(), ClusterConstant.METHOD_OPS_FOR_VALUE)
              .invoke(template);
      final Class<?> opsType = resolveOpsTargetType(ops, ClusterConstant.CLASS_VALUE_OPERATIONS);
      final Object value =
          ReflectionMetadataCacheUtil.resolveMethod(opsType, BridgeConstant.STR_GET, Object.class)
              .invoke(ops, key);
      if (Objects.isNull(value)) {
        return null;
      }
      return String.valueOf(value);
    } catch (final Exception ex) {
      return null;
    }
  }

  /** Deletes a Redis key via {@code StringRedisTemplate#delete(Object)}. */
  public static boolean deleteKey(final Object template, final String key) {
    if (Objects.isNull(template)) {
      return false;
    }
    try {
      final Object res =
          ReflectionMetadataCacheUtil.resolveMethod(
                  template.getClass(), ClusterConstant.METHOD_DELETE, Object.class)
              .invoke(template, key);
      return Boolean.TRUE.equals(res);
    } catch (final Exception ex) {
      return false;
    }
  }

  /** Checks existence of a Redis key via {@code StringRedisTemplate#hasKey(Object)}. */
  public static boolean hasKey(final Object template, final String key) {
    if (Objects.isNull(template)) {
      return false;
    }
    try {
      final Object res =
          ReflectionMetadataCacheUtil.resolveMethod(
                  template.getClass(), ClusterConstant.METHOD_HAS_KEY, Object.class)
              .invoke(template, key);
      return Boolean.TRUE.equals(res);
    } catch (final Exception ex) {
      log.warn(ClusterConstant.LOG_WARN_LOCK_REDIS_FAILED, key, ex.getMessage());
      return false;
    }
  }

  /** Appends a bounded JSON entry onto a Redis list and applies retention TTL. */
  public static void pushBoundedList(
      final Object template, final String key, final String json, final int maxEntries) {
    if (Objects.isNull(template)) {
      return;
    }
    try {
      final Object ops =
          ReflectionMetadataCacheUtil.resolveMethod(
                  template.getClass(), ClusterConstant.METHOD_OPS_FOR_LIST)
              .invoke(template);
      final Class<?> opsType = resolveOpsTargetType(ops, ClusterConstant.CLASS_LIST_OPERATIONS);
      ReflectionMetadataCacheUtil.resolveMethod(
              opsType, ClusterConstant.METHOD_RIGHT_PUSH, Object.class, Object.class)
          .invoke(ops, key, json);
      final long start = -Math.max(CommonConstant.ONE, maxEntries);
      ReflectionMetadataCacheUtil.resolveMethod(
              opsType, ClusterConstant.METHOD_TRIM, Object.class, long.class, long.class)
          .invoke(ops, key, start, ClusterConstant.LIST_TAIL_INDEX);
    } catch (final Exception ignored) {
      // Handled gracefully when optional Redis list op is unavailable
    }
  }

  /** Applies TTL expiry in seconds onto a Redis key. */
  public static void expireSeconds(
      final Object template, final String key, final long ttlSeconds) {
    if (Objects.isNull(template)) {
      return;
    }
    try {
      ReflectionMetadataCacheUtil.resolveMethod(
              template.getClass(),
              ClusterConstant.METHOD_EXPIRE,
              Object.class,
              long.class,
              TimeUnit.class)
          .invoke(template, key, ttlSeconds, TimeUnit.SECONDS);
    } catch (final Exception ignored) {
      // Handled gracefully
    }
  }

  /** Reads all items stored inside a Redis list. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static List<String> readList(final Object template, final String key) {
    if (Objects.isNull(template)) {
      return Collections.emptyList();
    }
    try {
      final Object ops =
          ReflectionMetadataCacheUtil.resolveMethod(
                  template.getClass(), ClusterConstant.METHOD_OPS_FOR_LIST)
              .invoke(template);
      final Class<?> opsType = resolveOpsTargetType(ops, ClusterConstant.CLASS_LIST_OPERATIONS);
      final Object res =
          ReflectionMetadataCacheUtil.resolveMethod(
                  opsType,
                  ClusterConstant.METHOD_RANGE,
                  Object.class,
                  long.class,
                  long.class)
              .invoke(ops, key, ClusterConstant.DEFAULT_LONG_ZERO, ClusterConstant.LIST_TAIL_INDEX);
      if (res instanceof List<?> list) {
        return (List<String>) list;
      }
    } catch (final Exception ignored) {
      // Fallback below
    }
    return Collections.emptyList();
  }

  /** Records a cluster Redis operation metric when {@code ClusterAndFeatureMetricsHelper} is present. */
  public static void recordClusterMetric(
      final RuntimeContext frameworkContext, final String subsystem, final String outcome) {
    if (Objects.isNull(frameworkContext)) {
      return;
    }
    try {
      final io.github.natswarchuan.module.metrics.helper.ClusterAndFeatureMetricsHelper helper =
          frameworkContext.getBean(
              io.github.natswarchuan.module.metrics.helper.ClusterAndFeatureMetricsHelper.class);
      if (Objects.nonNull(helper)) {
        helper.recordClusterRedisOp(subsystem, outcome);
      }
    } catch (final Exception ignored) {
      // Optional Micrometer bean absent in minimal deployments
    }
  }
}
