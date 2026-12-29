package io.github.natswarchuan.module.cluster.provider;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.exception.ServiceUnavailableBusinessException;
import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import io.github.natswarchuan.module.cluster.util.RedisClientBridgeUtil;
import io.github.natswarchuan.module.lock.dto.LockAcquireRequestDto;
import io.github.natswarchuan.module.lock.provider.DistributedLockProvider;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;

/**
 * Multi-pod Redis {@link DistributedLockProvider} using atomic Lua {@code SET NX PX} acquisition
 * and token-verified compare-and-delete release. Leases are <strong>non-reentrant</strong>.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Slf4j
public final class RedisDistributedLockProvider implements DistributedLockProvider {

  private final RuntimeContext frameworkContext;
  private final AtomicReference<Object> templateRef;
  private final String keyPrefix;

  /** Primary DI constructor resolving {@code StringRedisTemplate} lazily from context. */
  public RedisDistributedLockProvider(
      final RuntimeContext frameworkContext, final ControllerToApiProperties properties) {
    this.frameworkContext = frameworkContext;
    this.templateRef = new AtomicReference<>();
    this.keyPrefix =
        RedisClientBridgeUtil.resolveKeyPrefix(properties) + ClusterConstant.PREFIX_LOCK;
  }

  /** Direct constructor for unit tests providing a stubbed {@code StringRedisTemplate}. */
  public RedisDistributedLockProvider(final Object stringRedisTemplate, final String keyPrefix) {
    this.frameworkContext = null;
    this.templateRef = new AtomicReference<>(stringRedisTemplate);
    this.keyPrefix =
        Objects.requireNonNullElse(keyPrefix, ClusterConstant.DEFAULT_KEY_PREFIX)
            + ClusterConstant.PREFIX_LOCK;
  }

  /** {@inheritDoc} */
  @Override
  public boolean tryAcquireLockWithToken(final LockAcquireRequestDto request) {
    if (Objects.isNull(request)) {
      return false;
    }
    if (Objects.isNull(request.getLockKey())) {
      return false;
    }
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    final long leaseMs = Math.max(ClusterConstant.MIN_REDIS_TTL_MILLIS, request.getLeaseMs());
    final Long acquired =
        RedisClientBridgeUtil.executeLongScript(
            template,
            ClusterConstant.LUA_SET_NX_PX,
            List.of(keyPrefix + request.getLockKey()),
            new Object[] {
              Objects.requireNonNullElse(request.getOwnerToken(), CommonConstant.EMPTY_STRING),
              String.valueOf(leaseMs)
            });
    if (Objects.isNull(acquired)) {
      RedisClientBridgeUtil.recordClusterMetric(
          frameworkContext, ClusterConstant.SUBSYSTEM_LOCK,
          io.github.natswarchuan.module.metrics.constant.MetricConstant.OUTCOME_DENIED);
      log.warn(ClusterConstant.LOG_WARN_LOCK_REDIS_FAILED, request.getLockKey(), ClusterConstant.DEPENDENCY_REDIS);
      throw new ServiceUnavailableBusinessException(
          ClusterConstant.DEPENDENCY_REDIS, request.getLockKey());
    }
    RedisClientBridgeUtil.recordClusterMetric(
        frameworkContext, ClusterConstant.SUBSYSTEM_LOCK,
        io.github.natswarchuan.module.metrics.constant.MetricConstant.OUTCOME_ALLOWED);
    return Objects.equals(acquired, ClusterConstant.LUA_SUCCESS);
  }

  /** {@inheritDoc} */
  @Override
  public void releaseLockWithToken(final String lockKey, final String ownerToken) {
    if (Objects.isNull(lockKey)) {
      return;
    }
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    RedisClientBridgeUtil.executeLongScript(
        template,
        ClusterConstant.LUA_COMPARE_AND_DELETE,
        List.of(keyPrefix + lockKey),
        new Object[] {Objects.requireNonNullElse(ownerToken, CommonConstant.EMPTY_STRING)});
  }

  /** {@inheritDoc} */
  @Override
  public boolean isLocked(final String lockKey) {
    if (Objects.isNull(lockKey)) {
      return false;
    }
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    return RedisClientBridgeUtil.hasKey(template, keyPrefix + lockKey);
  }
}
