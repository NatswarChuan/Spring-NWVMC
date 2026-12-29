package io.github.natswarchuan.module.cluster.provider;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.exception.ServiceUnavailableBusinessException;
import io.github.natswarchuan.module.cluster.constant.ClusterConstant;
import io.github.natswarchuan.module.cluster.util.RedisClientBridgeUtil;
import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;
import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentSaveRequestDto;
import io.github.natswarchuan.module.idempotent.provider.IdempotencyStoreProvider;
import io.github.natswarchuan.module.idempotent.util.IdempotentClaimFencingUtil;
import io.github.natswarchuan.module.idempotent.util.IdempotentEntryComputationUtil;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;

/**
 * Multi-pod Redis {@link IdempotencyStoreProvider} using distinct {@code EVAL|}, {@code PROC|},
 * and {@code HIT|} prefixes with atomic Lua fencing and fail-closed HTTP 503 outage handling.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
@Slf4j
public final class RedisIdempotencyStoreProvider implements IdempotencyStoreProvider {

  private final RuntimeContext frameworkContext;
  private final AtomicReference<Object> templateRef;
  private final String keyPrefix;

  /** Primary DI constructor resolving {@code StringRedisTemplate} lazily from context. */
  public RedisIdempotencyStoreProvider(
      final RuntimeContext frameworkContext, final ControllerToApiProperties properties) {
    this.frameworkContext = frameworkContext;
    this.templateRef = new AtomicReference<>();
    this.keyPrefix =
        RedisClientBridgeUtil.resolveKeyPrefix(properties) + ClusterConstant.PREFIX_IDEMPOTENCY;
  }

  /** Direct constructor for unit tests providing a stubbed {@code StringRedisTemplate}. */
  public RedisIdempotencyStoreProvider(final Object stringRedisTemplate, final String keyPrefix) {
    this.frameworkContext = null;
    this.templateRef = new AtomicReference<>(stringRedisTemplate);
    this.keyPrefix =
        Objects.requireNonNullElse(keyPrefix, ClusterConstant.DEFAULT_KEY_PREFIX)
            + ClusterConstant.PREFIX_IDEMPOTENCY;
  }

  /** {@inheritDoc} */
  @Override
  public IdempotentRecordDto evaluateIdempotency(
      final String idempotencyKey, final String rawPayload, final long ttlSeconds) {
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    final String redisKey = keyPrefix + idempotencyKey;
    final String payloadHash = IdempotentEntryComputationUtil.computePayloadHash(rawPayload);
    final long ttlMs = toMillis(ttlSeconds);
    final Long claimed =
        RedisClientBridgeUtil.executeLongScript(
            template,
            ClusterConstant.LUA_SET_NX_PX,
            List.of(redisKey),
            new Object[] {ClusterConstant.STATE_EVAL_PREFIX + payloadHash, String.valueOf(ttlMs)});
    if (Objects.isNull(claimed)) {
      RedisClientBridgeUtil.recordClusterMetric(
          frameworkContext, ClusterConstant.SUBSYSTEM_IDEMPOTENCY,
          io.github.natswarchuan.module.metrics.constant.MetricConstant.OUTCOME_DENIED);
      throw unavailable(idempotencyKey);
    }
    RedisClientBridgeUtil.recordClusterMetric(
        frameworkContext, ClusterConstant.SUBSYSTEM_IDEMPOTENCY,
        io.github.natswarchuan.module.metrics.constant.MetricConstant.OUTCOME_ALLOWED);
    if (Objects.equals(claimed, ClusterConstant.LUA_SUCCESS)) {
      return null;
    }
    return buildExistingRecordDto(template, redisKey, idempotencyKey);
  }

  /** Reads stored Redis entry distinguishing {@code HIT|}, {@code EVAL|}, and {@code PROC|}. */
  public IdempotentRecordDto buildExistingRecordDto(
      final Object template, final String redisKey, final String idempotencyKey) {
    final String stored = RedisClientBridgeUtil.getString(template, redisKey);
    String status = IdempotentConstant.STATUS_PROCESSING;
    String storedHash = CommonConstant.EMPTY_STRING;
    if (Objects.nonNull(stored)) {
      if (stored.startsWith(ClusterConstant.STATE_HIT_PREFIX)) {
        status = IdempotentConstant.STATUS_HIT;
        storedHash = stored.substring(ClusterConstant.STATE_HIT_PREFIX.length());
      } else if (stored.startsWith(ClusterConstant.STATE_EVAL_PREFIX)) {
        storedHash = stored.substring(ClusterConstant.STATE_EVAL_PREFIX.length());
      } else if (stored.startsWith(ClusterConstant.STATE_PROC_PREFIX)) {
        storedHash = CommonConstant.EMPTY_STRING;
      } else {
        storedHash = stored;
      }
    }
    return IdempotentRecordDto.builder()
        .idempotencyKey(idempotencyKey)
        .payloadHash(storedHash)
        .status(status)
        .createdAt(Instant.now())
        .build();
  }

  /** {@inheritDoc} */
  @Override
  public void saveCompletedResponse(final IdempotentSaveRequestDto request) {
    if (Objects.isNull(request)) {
      return;
    }
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    final String redisKey = keyPrefix + request.getIdempotencyKey();
    final String payloadHash =
        IdempotentEntryComputationUtil.computePayloadHash(request.getRawPayload());
    final String expectedState = resolveExpectedState(request.getClaimToken(), payloadHash);
    final String completedState = ClusterConstant.STATE_HIT_PREFIX + payloadHash;
    final Long updated =
        RedisClientBridgeUtil.executeLongScript(
            template,
            ClusterConstant.LUA_COMPARE_AND_SET_PX,
            List.of(redisKey),
            new Object[] {expectedState, completedState, String.valueOf(toMillis(request.getTtlSeconds()))});
    if (!Objects.equals(updated, ClusterConstant.LUA_SUCCESS)) {
      log.warn(ClusterConstant.LOG_WARN_IDEMPOTENCY_CAS_REJECTED, request.getIdempotencyKey());
    }
  }

  /** Resolves expected Redis ownership value without stale-owner fallback. */
  public String resolveExpectedState(final String claimToken, final String payloadHash) {
    if (Objects.nonNull(claimToken)) {
      if (!claimToken.isBlank()) {
        return ClusterConstant.STATE_PROC_PREFIX + claimToken;
      }
    }
    return ClusterConstant.STATE_EVAL_PREFIX + payloadHash;
  }

  /** {@inheritDoc} */
  @Override
  public String claimInFlightKeyWithToken(final String key, final long ttlSeconds) {
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    final String token = IdempotentClaimFencingUtil.generateClaimToken();
    final Long acquired =
        RedisClientBridgeUtil.executeLongScript(
            template,
            ClusterConstant.LUA_SET_NX_PX,
            List.of(keyPrefix + key),
            new Object[] {
              ClusterConstant.STATE_PROC_PREFIX + token, String.valueOf(toMillis(ttlSeconds))
            });
    if (Objects.isNull(acquired)) {
      throw unavailable(key);
    }
    if (Objects.equals(acquired, ClusterConstant.LUA_SUCCESS)) {
      return token;
    }
    return null;
  }

  /** {@inheritDoc} */
  @Override
  public void markInFlightKeyCompletedWithToken(
      final String key, final long ttlSeconds, final String claimToken) {
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    final String safeToken = Objects.requireNonNullElse(claimToken, CommonConstant.EMPTY_STRING);
    final Long updated =
        RedisClientBridgeUtil.executeLongScript(
            template,
            ClusterConstant.LUA_COMPARE_AND_SET_PX,
            List.of(keyPrefix + key),
            new Object[] {
              ClusterConstant.STATE_PROC_PREFIX + safeToken,
              ClusterConstant.STATE_HIT_PREFIX + safeToken,
              String.valueOf(toMillis(ttlSeconds))
            });
    if (!Objects.equals(updated, ClusterConstant.LUA_SUCCESS)) {
      log.warn(ClusterConstant.LOG_WARN_IDEMPOTENCY_CAS_REJECTED, key);
    }
  }

  /** {@inheritDoc} */
  @Override
  public void removeInFlightKeyOnFailureWithToken(final String key, final String claimToken) {
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    final String safeToken = Objects.requireNonNullElse(claimToken, CommonConstant.EMPTY_STRING);
    final Long removed =
        RedisClientBridgeUtil.executeLongScript(
            template,
            ClusterConstant.LUA_COMPARE_AND_DELETE,
            List.of(keyPrefix + key),
            new Object[] {ClusterConstant.STATE_PROC_PREFIX + safeToken});
    if (!Objects.equals(removed, ClusterConstant.LUA_SUCCESS)) {
      log.warn(ClusterConstant.LOG_WARN_IDEMPOTENCY_CAS_REJECTED, key);
    }
  }

  /** Converts TTL seconds to bounded positive milliseconds. */
  public long toMillis(final long ttlSeconds) {
    return Math.max(
        ClusterConstant.MIN_REDIS_TTL_MILLIS, ttlSeconds * ClusterConstant.MILLIS_PER_SECOND);
  }

  /** Logs warning and constructs a fail-closed HTTP 503 exception for Redis outages. */
  public ServiceUnavailableBusinessException unavailable(final String key) {
    log.warn(ClusterConstant.LOG_WARN_IDEMPOTENCY_REDIS_UNAVAILABLE, key);
    return new ServiceUnavailableBusinessException(
        ClusterConstant.DEPENDENCY_REDIS,
        io.github.natswarchuan.common.constant.ErrorConstant.MSG_SERVICE_UNAVAILABLE);
  }

  /** {@inheritDoc} */
  @Override
  public void clearAll() {
    // Cluster-wide flush intentionally omitted to prevent accidental multi-pod data wipe.
  }
}
