package io.github.natswarchuan.module.cluster.provider;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.provider.RateLimiterProvider;
import io.github.natswarchuan.exception.RateLimitExceededException;
import io.github.natswarchuan.exception.ServiceUnavailableBusinessException;
import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import io.github.natswarchuan.module.cluster.util.RedisClientBridgeUtil;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;

/**
 * Multi-pod Redis {@link RateLimiterProvider} executing atomic Lua fixed-window {@code INCR} +
 * {@code PEXPIRE} quota enforcement across cluster replicas.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@Slf4j
public final class RedisRateLimiterProvider implements RateLimiterProvider {

  private final RuntimeContext frameworkContext;
  private final AtomicReference<Object> templateRef;
  private final String keyPrefix;

  /** Primary DI constructor resolving {@code StringRedisTemplate} lazily from context. */
  public RedisRateLimiterProvider(
      final RuntimeContext frameworkContext, final ControllerToApiProperties properties) {
    this.frameworkContext = frameworkContext;
    this.templateRef = new AtomicReference<>();
    this.keyPrefix =
        RedisClientBridgeUtil.resolveKeyPrefix(properties) + ClusterConstant.PREFIX_RATE_LIMIT;
  }

  /** Direct constructor for unit tests providing a stubbed {@code StringRedisTemplate}. */
  public RedisRateLimiterProvider(final Object stringRedisTemplate, final String keyPrefix) {
    this.frameworkContext = null;
    this.templateRef = new AtomicReference<>(stringRedisTemplate);
    this.keyPrefix =
        Objects.requireNonNullElse(keyPrefix, ClusterConstant.DEFAULT_KEY_PREFIX)
            + ClusterConstant.PREFIX_RATE_LIMIT;
  }

  /** {@inheritDoc} */
  @Override
  public int checkAndConsume(
      final String partitionKey, final int maxRequests, final int windowSeconds) {
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    final long windowMs =
        Math.max(
            ClusterConstant.MIN_REDIS_TTL_MILLIS,
            windowSeconds * ClusterConstant.MILLIS_PER_SECOND);
    final Long count =
        RedisClientBridgeUtil.executeLongScript(
            template,
            ClusterConstant.LUA_RATE_LIMIT_INCR,
            List.of(keyPrefix + partitionKey),
            new Object[] {String.valueOf(windowMs)});
    if (Objects.isNull(count)) {
      RedisClientBridgeUtil.recordClusterMetric(
          frameworkContext, ClusterConstant.SUBSYSTEM_RATE_LIMIT,
          io.github.natswarchuan.module.metrics.constant.MetricConstant.OUTCOME_DENIED);
      log.warn(ClusterConstant.LOG_WARN_RATE_LIMIT_REDIS_UNAVAILABLE, partitionKey);
      throw new ServiceUnavailableBusinessException(
          ClusterConstant.DEPENDENCY_REDIS,
          io.github.natswarchuan.common.constant.ErrorConstant.MSG_SERVICE_UNAVAILABLE);
    }
    if (count > maxRequests) {
      RedisClientBridgeUtil.recordClusterMetric(
          frameworkContext, ClusterConstant.SUBSYSTEM_RATE_LIMIT,
          io.github.natswarchuan.module.metrics.constant.MetricConstant.OUTCOME_DENIED);
      throw new RateLimitExceededException(partitionKey);
    }
    RedisClientBridgeUtil.recordClusterMetric(
        frameworkContext, ClusterConstant.SUBSYSTEM_RATE_LIMIT,
        io.github.natswarchuan.module.metrics.constant.MetricConstant.OUTCOME_ALLOWED);
    return (int) Math.max(CommonConstant.ZERO_LONG, maxRequests - count);
  }

  /** {@inheritDoc} */
  @Override
  public void resetKey(final String partitionKey) {
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    RedisClientBridgeUtil.deleteKey(template, keyPrefix + partitionKey);
  }
}
