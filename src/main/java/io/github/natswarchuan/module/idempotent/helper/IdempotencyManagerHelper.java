package io.github.natswarchuan.module.idempotent.helper;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.idempotent.constant.IdempotencyCacheConstant;
import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;
import io.github.natswarchuan.module.idempotent.dto.IdempotentAopClaimRequestDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentCompletionRequestDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentEntryComputeRequestDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentSaveRequestDto;
import io.github.natswarchuan.module.idempotent.provider.IdempotencyStoreProvider;
import io.github.natswarchuan.module.idempotent.provider.IdempotentRecordExpiryProvider;
import io.github.natswarchuan.module.idempotent.util.IdempotentClaimFencingUtil;
import io.github.natswarchuan.module.idempotent.util.IdempotentEntryComputationUtil;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper orchestrating atomic distributed idempotency locks, SHA-256 payload hashing, and bounded
 * Caffeine L1 caching implementing {@link IdempotencyStoreProvider}.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-11-07
 */
@AutoComponent
@Slf4j
public final class IdempotencyManagerHelper implements IdempotencyStoreProvider {

  private final Cache<String, IdempotentRecordDto> cacheStore =
      Caffeine.newBuilder()
          .maximumSize(IdempotencyCacheConstant.MAX_CACHE_ENTRIES)
          .expireAfter(new IdempotentRecordExpiryProvider())
          .build();

  /** {@inheritDoc} */
  @Override
  public IdempotentRecordDto evaluateIdempotency(
      final String idempotencyKey, final String rawPayload, final long ttlSeconds) {
    log.debug(IdempotentConstant.LOG_START_CHECK, idempotencyKey);
    try {
      IdempotentEntryComputationUtil.validateNonBlankKey(idempotencyKey);
      final String payloadHash = IdempotentEntryComputationUtil.computePayloadHash(rawPayload);
      final Instant now = Instant.now();
      final long safeTtl = IdempotentEntryComputationUtil.resolveSafeTtl(ttlSeconds);
      final AtomicReference<IdempotentRecordDto> hitHolder = new AtomicReference<>();
      cacheStore
          .asMap()
          .compute(
              idempotencyKey,
              (key, existing) ->
                  IdempotentEntryComputationUtil.computeNextIdempotencyEntry(
                      IdempotentEntryComputeRequestDto.builder()
                          .key(key)
                          .existing(existing)
                          .payloadHash(payloadHash)
                          .now(now)
                          .safeTtl(safeTtl)
                          .hitHolder(hitHolder)
                          .build()));
      final IdempotentRecordDto hitRecord = hitHolder.get();
      if (Objects.nonNull(hitRecord)) {
        log.debug(IdempotentConstant.LOG_HIT_CACHED, idempotencyKey);
        return hitRecord;
      }
      log.debug(IdempotentConstant.LOG_MISS_PROCEEDING, idempotencyKey);
      return null;
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_EVALUATE_IDEMPOTENCY);
    }
  }

  /** {@inheritDoc} */
  @Override
  public void saveCompletedResponse(final IdempotentSaveRequestDto request) {
    if (Objects.isNull(request)) {
      log.debug(IdempotentConstant.LOG_START_REGISTER_RESPONSE, CommonConstant.EMPTY_STRING);
      log.debug(
          IdempotentConstant.LOG_REGISTER_RESPONSE,
          CommonConstant.EMPTY_STRING,
          CommonConstant.ZERO);
      return;
    }
    log.debug(IdempotentConstant.LOG_START_REGISTER_RESPONSE, request.getIdempotencyKey());
    try {
      if (Objects.isNull(request.getIdempotencyKey())) {
        return;
      }
      cacheStore
          .asMap()
          .compute(
              request.getIdempotencyKey(),
              (key, existing) ->
                  IdempotentEntryComputationUtil.buildCompletedRecordEntry(key, request, existing));
    } finally {
      log.debug(
          IdempotentConstant.LOG_REGISTER_RESPONSE,
          request.getIdempotencyKey(),
          request.getHttpStatusCode());
    }
  }

  /** {@inheritDoc} */
  @Override
  public boolean claimInFlightKey(final String key, final long ttlSeconds) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_CLAIM_IN_FLIGHT);
    try {
      return Objects.nonNull(claimInFlightKeyWithToken(key, ttlSeconds));
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_CLAIM_IN_FLIGHT);
    }
  }

  /** {@inheritDoc} */
  @Override
  public String claimInFlightKeyWithToken(final String key, final long ttlSeconds) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_CLAIM_IN_FLIGHT_WITH_TOKEN);
    try {
      IdempotentEntryComputationUtil.validateNonBlankKey(key);
      final String scopedKey = IdempotentConstant.PREFIX_AOP_KEY + key;
      final String mintedToken = IdempotentClaimFencingUtil.generateClaimToken();
      cacheStore
          .asMap()
          .compute(
              scopedKey,
              (mapKey, existing) ->
                  IdempotentEntryComputationUtil.computeAopInFlightEntry(
                      IdempotentAopClaimRequestDto.builder()
                          .scopedKey(mapKey)
                          .existing(existing)
                          .ttlSeconds(ttlSeconds)
                          .mintedClaimToken(mintedToken)
                          .build()));
      return mintedToken;
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_CLAIM_IN_FLIGHT_WITH_TOKEN);
    }
  }

  /** {@inheritDoc} */
  @Override
  public void markInFlightKeyCompleted(final String key, final long ttlSeconds) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_MARK_IN_FLIGHT_COMPLETED);
    try {
      markInFlightKeyCompletedWithToken(key, ttlSeconds, null);
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_MARK_IN_FLIGHT_COMPLETED);
    }
  }

  /** {@inheritDoc} */
  @Override
  public void markInFlightKeyCompletedWithToken(
      final String key, final long ttlSeconds, final String claimToken) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_MARK_IN_FLIGHT_COMPLETED_WITH_TOKEN);
    try {
      if (Objects.isNull(key)) {
        return;
      }
      final String scopedKey = IdempotentConstant.PREFIX_AOP_KEY + key;
      final long safeTtl = IdempotentEntryComputationUtil.resolveSafeTtl(ttlSeconds);
      cacheStore
          .asMap()
          .compute(
              scopedKey,
              (mapKey, existing) ->
                  IdempotentClaimFencingUtil.completeAopEntryIfOwned(
                      IdempotentCompletionRequestDto.builder()
                          .scopedKey(mapKey)
                          .existing(existing)
                          .safeTtl(safeTtl)
                          .callerClaimToken(claimToken)
                          .build()));
    } finally {
      log.debug(
          LogConstant.FINISH_METHOD, IdempotentConstant.OP_MARK_IN_FLIGHT_COMPLETED_WITH_TOKEN);
    }
  }

  /** {@inheritDoc} */
  @Override
  public void removeInFlightKeyOnFailure(final String key) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_REMOVE_IN_FLIGHT_FAILURE);
    try {
      removeInFlightKeyOnFailureWithToken(key, null);
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_REMOVE_IN_FLIGHT_FAILURE);
    }
  }

  /** {@inheritDoc} */
  @Override
  public void removeInFlightKeyOnFailureWithToken(final String key, final String claimToken) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_REMOVE_IN_FLIGHT_FAILURE_WITH_TOKEN);
    try {
      if (Objects.isNull(key)) {
        return;
      }
      final String scopedKey = IdempotentConstant.PREFIX_AOP_KEY + key;
      cacheStore
          .asMap()
          .computeIfPresent(
              scopedKey,
              (mapKey, existing) ->
                  IdempotentClaimFencingUtil.resolveFailureEviction(existing, claimToken));
    } finally {
      log.debug(
          LogConstant.FINISH_METHOD, IdempotentConstant.OP_REMOVE_IN_FLIGHT_FAILURE_WITH_TOKEN);
    }
  }

  /** {@inheritDoc} */
  @Override
  public void clearAll() {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_CLEAR_ALL);
    cacheStore.invalidateAll();
    log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_CLEAR_ALL);
  }
}
