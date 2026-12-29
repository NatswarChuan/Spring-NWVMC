package io.github.natswarchuan.module.cluster.provider;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.bridge.RuntimeContext;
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
 * Multi-pod Redis {@link IdempotencyStoreProvider} using atomic Lua {@code SET NX PX},
 * compare-and-set completion, and compare-and-delete failure release with UUIDv7 fencing tokens.
 *
 * @author NatswarChuan
 * @version 0.1.7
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
    final long ttlMs =
        Math.max(
            ClusterConstant.MIN_REDIS_TTL_MILLIS,
            ttlSeconds * ClusterConstant.MILLIS_PER_SECOND);
    final Long claimed =
        RedisClientBridgeUtil.executeLongScript(
            template,
            ClusterConstant.LUA_SET_NX_PX,
            List.of(redisKey),
            new Object[] {payloadHash, String.valueOf(ttlMs)});
    if (Objects.equals(claimed, ClusterConstant.LUA_SUCCESS)) {
      return null;
    }
    return buildExistingRecordDto(template, redisKey, idempotencyKey);
  }

  /** Reads stored Redis entry state and original stored hash to distinguish HIT vs PROCESSING. */
  public IdempotentRecordDto buildExistingRecordDto(
      final Object template, final String redisKey, final String idempotencyKey) {
    final String stored = RedisClientBridgeUtil.getString(template, redisKey);
    String status = IdempotentConstant.STATUS_PROCESSING;
    String storedHash = CommonConstant.EMPTY_STRING;
    final String hitPrefix = ClusterConstant.STATE_HIT + ClusterConstant.TOKEN_STATUS_SEPARATOR;
    if (Objects.nonNull(stored)) {
      storedHash = stored;
      if (stored.startsWith(hitPrefix)) {
        status = IdempotentConstant.STATUS_HIT;
        storedHash = stored.substring(hitPrefix.length());
      } else if (Objects.equals(stored, ClusterConstant.STATE_HIT)) {
        status = IdempotentConstant.STATUS_HIT;
        storedHash = CommonConstant.EMPTY_STRING;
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
    final long ttlMs =
        Math.max(
            ClusterConstant.MIN_REDIS_TTL_MILLIS,
            request.getTtlSeconds() * ClusterConstant.MILLIS_PER_SECOND);
    final String payloadHash =
        IdempotentEntryComputationUtil.computePayloadHash(request.getRawPayload());
    String expectedValue = request.getClaimToken();
    final boolean hasClaimToken = Objects.nonNull(expectedValue) && !expectedValue.isBlank();
    if (!hasClaimToken) {
      expectedValue = payloadHash;
    }
    final String ttlText = String.valueOf(ttlMs);
    Long updated = executeCompletionCas(template, redisKey, List.of(expectedValue, ttlText));
    if (!Objects.equals(updated, ClusterConstant.LUA_SUCCESS)) {
      if (hasClaimToken) {
        updated = executeCompletionCas(template, redisKey, List.of(payloadHash, ttlText));
      }
    }
    if (!Objects.equals(updated, ClusterConstant.LUA_SUCCESS)) {
      log.warn(ClusterConstant.LOG_WARN_IDEMPOTENCY_CAS_REJECTED, request.getIdempotencyKey());
    }
  }

  /** Executes atomic CAS transitioning an idempotency key to {@code HIT|<expectedValue>}. */
  public Long executeCompletionCas(
      final Object template, final String redisKey, final List<String> expectedAndTtl) {
    final String expectedValue = expectedAndTtl.get(CommonConstant.ZERO);
    final String ttlText = expectedAndTtl.get(CommonConstant.ONE);
    return RedisClientBridgeUtil.executeLongScript(
        template,
        ClusterConstant.LUA_COMPARE_AND_SET_PX,
        List.of(redisKey),
        new Object[] {
          expectedValue,
          ClusterConstant.STATE_HIT + ClusterConstant.TOKEN_STATUS_SEPARATOR + expectedValue,
          ttlText
        });
  }

  /** {@inheritDoc} */
  @Override
  public String claimInFlightKeyWithToken(final String key, final long ttlSeconds) {
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    final String token = IdempotentClaimFencingUtil.generateClaimToken();
    final long ttlMs =
        Math.max(
            ClusterConstant.MIN_REDIS_TTL_MILLIS,
            ttlSeconds * ClusterConstant.MILLIS_PER_SECOND);
    final Long acquired =
        RedisClientBridgeUtil.executeLongScript(
            template,
            ClusterConstant.LUA_SET_NX_PX,
            List.of(keyPrefix + key),
            new Object[] {token, String.valueOf(ttlMs)});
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
    final long ttlMs =
        Math.max(
            ClusterConstant.MIN_REDIS_TTL_MILLIS,
            ttlSeconds * ClusterConstant.MILLIS_PER_SECOND);
    final String token = Objects.requireNonNullElse(claimToken, CommonConstant.EMPTY_STRING);
    RedisClientBridgeUtil.executeLongScript(
        template,
        ClusterConstant.LUA_COMPARE_AND_SET_PX,
        List.of(keyPrefix + key),
        new Object[] {
          token,
          ClusterConstant.STATE_HIT + ClusterConstant.TOKEN_STATUS_SEPARATOR + token,
          String.valueOf(ttlMs)
        });
  }

  /** {@inheritDoc} */
  @Override
  public void removeInFlightKeyOnFailureWithToken(final String key, final String claimToken) {
    final Object template = RedisClientBridgeUtil.resolveTemplate(templateRef, frameworkContext);
    RedisClientBridgeUtil.executeLongScript(
        template,
        ClusterConstant.LUA_COMPARE_AND_DELETE,
        List.of(keyPrefix + key),
        new Object[] {Objects.requireNonNullElse(claimToken, CommonConstant.EMPTY_STRING)});
  }

  /** {@inheritDoc} */
  @Override
  public void clearAll() {
    // Cluster-wide flush intentionally omitted to prevent accidental multi-pod data wipe.
  }
}
