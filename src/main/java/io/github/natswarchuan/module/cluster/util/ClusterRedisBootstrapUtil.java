package io.github.natswarchuan.module.cluster.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.BeanDefinitionReflectionBridge;
import io.github.natswarchuan.core.bridge.PureJavaBeanRegistrarBridge;
import io.github.natswarchuan.core.provider.RateLimiterProvider;
import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import io.github.natswarchuan.module.cluster.helper.RedisRealtimePubSubBroadcasterHelper;
import io.github.natswarchuan.module.cluster.provider.RedisAuditTrailStoreProvider;
import io.github.natswarchuan.module.cluster.provider.RedisDistributedLockProvider;
import io.github.natswarchuan.module.cluster.provider.RedisIdempotencyStoreProvider;
import io.github.natswarchuan.module.cluster.provider.RedisRateLimiterProvider;
import io.github.natswarchuan.module.idempotent.provider.IdempotencyStoreProvider;
import io.github.natswarchuan.module.lock.provider.DistributedLockProvider;
import io.github.natswarchuan.module.timetravel.provider.AuditTrailStoreProvider;
import java.util.Objects;

/**
 * Pure-Java conditional registrar installing the 5 built-in multi-pod Redis SPI bean definitions
 * BEFORE component scanning when {@code app.framework.cluster.redis-enabled=true} and {@code
 * StringRedisTemplate} is present on the classpath.
 *
 * <p>Host-defined custom SPI beans always win; JVM-local defaults automatically back off via {@link
 * PureJavaBeanRegistrarBridge#isDefaultSpiSupersededByHostBean}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public final class ClusterRedisBootstrapUtil {

  private ClusterRedisBootstrapUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Registers Redis SPI bean definitions when cluster Redis mode and driver class are active. */
  public static void registerIfEnabled(
      final Object beanRegistry, final ControllerToApiProperties properties) {
    if (Objects.isNull(beanRegistry)) {
      return;
    }
    if (!isClusterRedisEnabled(properties)) {
      return;
    }
    final Class<?> templateType =
        ReflectionMetadataCacheUtil.resolveClass(ClusterConstant.CLASS_STRING_REDIS_TEMPLATE);
    if (Objects.isNull(templateType)) {
      return;
    }
    registerClusterDefinitions(beanRegistry);
  }

  /** Returns {@code true} only when {@code app.framework.cluster.redis-enabled=true}. */
  public static boolean isClusterRedisEnabled(final ControllerToApiProperties properties) {
    if (Objects.isNull(properties)) {
      return false;
    }
    if (Objects.isNull(properties.getCluster())) {
      return false;
    }
    return properties.getCluster().isRedisEnabled();
  }

  /** Registers the 5 Redis multi-pod SPI bean definitions unless superseded by host beans. */
  public static void registerClusterDefinitions(final Object beanRegistry) {
    registerSpiIfAbsent(
        beanRegistry,
        IdempotencyStoreProvider.class,
        ClusterConstant.BEAN_REDIS_IDEMPOTENCY,
        RedisIdempotencyStoreProvider.class);
    registerSpiIfAbsent(
        beanRegistry,
        DistributedLockProvider.class,
        ClusterConstant.BEAN_REDIS_LOCK,
        RedisDistributedLockProvider.class);
    registerSpiIfAbsent(
        beanRegistry,
        RateLimiterProvider.class,
        ClusterConstant.BEAN_REDIS_RATE_LIMITER,
        RedisRateLimiterProvider.class);
    registerSpiIfAbsent(
        beanRegistry,
        AuditTrailStoreProvider.class,
        ClusterConstant.BEAN_REDIS_AUDIT,
        RedisAuditTrailStoreProvider.class);
    if (!BeanDefinitionReflectionBridge.isBeanAlreadyPresent(
        beanRegistry, ClusterConstant.BEAN_REDIS_REALTIME)) {
      PureJavaBeanRegistrarBridge.registerClassBeanDefinition(
          beanRegistry,
          ClusterConstant.BEAN_REDIS_REALTIME,
          RedisRealtimePubSubBroadcasterHelper.class);
    }
  }

  /** Registers {@code implClass} only when no host bean already implements {@code spiType}. */
  public static void registerSpiIfAbsent(
      final Object beanRegistry,
      final Class<?> spiType,
      final String beanName,
      final Class<?> implClass) {
    if (BeanDefinitionReflectionBridge.hasExistingBeanForType(beanRegistry, spiType)) {
      return;
    }
    if (BeanDefinitionReflectionBridge.isBeanAlreadyPresent(beanRegistry, beanName)) {
      return;
    }
    PureJavaBeanRegistrarBridge.registerClassBeanDefinition(beanRegistry, beanName, implClass);
  }
}
