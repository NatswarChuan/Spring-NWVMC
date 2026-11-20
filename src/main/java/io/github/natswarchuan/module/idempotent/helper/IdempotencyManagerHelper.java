package io.github.natswarchuan.module.idempotent.helper;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.util.ConstantTimeComparisonUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.exception.ConflictBusinessException;
import io.github.natswarchuan.module.idempotent.constant.IdempotencyCacheConstant;
import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;
import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentSaveRequestDto;
import io.github.natswarchuan.module.idempotent.exception.IdempotencyException;
import io.github.natswarchuan.module.idempotent.provider.IdempotencyStoreProvider;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper class orchestrating atomic distributed idempotency locks, payload hashing, and bounded
 * Caffeine L1 caching implementing {@link IdempotencyStoreProvider}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-07
 */
@AutoComponent
@Slf4j
public final class IdempotencyManagerHelper implements IdempotencyStoreProvider {

  private final Cache<String, IdempotentRecordDto> cacheStore =
      Caffeine.newBuilder().maximumSize(IdempotencyCacheConstant.MAX_CACHE_ENTRIES).build();

  /** {@inheritDoc} */
  @Override
  public IdempotentRecordDto evaluateIdempotency(
      final String idempotencyKey, final String rawPayload, final long ttlSeconds) {
    log.debug(IdempotentConstant.LOG_START_CHECK, idempotencyKey);
    validateNonBlankKey(idempotencyKey);
    final String payloadHash = computePayloadHash(rawPayload);
    final Instant now = Instant.now();
    final long safeTtl = resolveSafeTtl(ttlSeconds);
    final AtomicReference<IdempotentRecordDto> hitHolder = new AtomicReference<>();
    cacheStore
        .asMap()
        .compute(
            idempotencyKey,
            (key, existing) ->
                computeNextIdempotencyEntry(
                    key, existing, payloadHash, now, safeTtl, hitHolder));
    final IdempotentRecordDto hitRecord = hitHolder.get();
    if (Objects.nonNull(hitRecord)) {
      log.debug(IdempotentConstant.LOG_HIT_CACHED, idempotencyKey);
    }
    return hitRecord;
  }

  /**
   * Validates that incoming idempotency header key is neither null nor blank.
   *
   * @param idempotencyKey client idempotency key
   */
  public void validateNonBlankKey(final String idempotencyKey) {
    if (Objects.isNull(idempotencyKey)) {
      throw new IdempotencyException(
          StandardHttpStatus.BAD_REQUEST,
          IdempotentConstant.ERR_KEY_MISSING,
          CommonConstant.STR_IDEMPOTENCY_KEY_HEADER_IS_REQUIRED);
    }
    if (idempotencyKey.isBlank()) {
      throw new IdempotencyException(
          StandardHttpStatus.BAD_REQUEST,
          IdempotentConstant.ERR_KEY_MISSING,
          CommonConstant.STR_IDEMPOTENCY_KEY_HEADER_CANNOT_BE_BLA);
    }
  }

  /**
   * Atomically computes the next map entry inside Caffeine's concurrent compute bucket lock,
   * eliminating check-then-put race conditions between parallel identical requests.
   *
   * @param key idempotency token
   * @param existing prior cached entry if present
   * @param payloadHash computed SHA-256 request digest
   * @param now current evaluation instant
   * @param safeTtl resolved positive TTL in seconds
   * @param hitHolder output carrier set on valid cached replay hits
   * @return retained hit record or newly claimed processing entry
   */
  public IdempotentRecordDto computeNextIdempotencyEntry(
      final String key,
      final IdempotentRecordDto existing,
      final String payloadHash,
      final Instant now,
      final long safeTtl,
      final AtomicReference<IdempotentRecordDto> hitHolder) {
    if (isRecordStillValid(existing, now)) {
      validateExistingRecordConflict(key, payloadHash, existing);
      hitHolder.set(existing);
      return existing;
    }
    return IdempotentRecordDto.builder()
        .idempotencyKey(key)
        .payloadHash(payloadHash)
        .status(IdempotentConstant.STATUS_PROCESSING)
        .createdAt(now)
        .expiresAt(now.plusSeconds(safeTtl))
        .build();
  }

  /**
   * Determines whether a cached idempotency record exists and has not reached expiration.
   *
   * @param existing candidate record (nullable)
   * @param now comparison timestamp
   * @return {@code true} if active and unexpired
   */
  public boolean isRecordStillValid(final IdempotentRecordDto existing, final Instant now) {
    if (Objects.isNull(existing)) {
      return false;
    }
    return !now.isAfter(existing.getExpiresAt());
  }

  /**
   * Resolves a non-expired cached idempotency record, evicting stale entries immediately.
   *
   * @param idempotencyKey client idempotency key
   * @param now evaluation timestamp
   * @return active record or {@code null} when missing or expired
   */
  public IdempotentRecordDto resolveActiveExistingRecord(
      final String idempotencyKey, final Instant now) {
    final IdempotentRecordDto existing = cacheStore.getIfPresent(idempotencyKey);
    if (Objects.isNull(existing)) {
      return null;
    }
    if (now.isAfter(existing.getExpiresAt())) {
      cacheStore.invalidate(idempotencyKey);
      return null;
    }
    return existing;
  }

  /**
   * Validates concurrent in-flight lock and request payload integrity against an existing record.
   *
   * @param idempotencyKey client idempotency key
   * @param payloadHash computed SHA-256 request digest
   * @param existing active cached record
   */
  public void validateExistingRecordConflict(
      final String idempotencyKey, final String payloadHash, final IdempotentRecordDto existing) {
    if (IdempotentConstant.STATUS_PROCESSING.equals(existing.getStatus())) {
      throw new IdempotencyException(
          StandardHttpStatus.CONFLICT,
          IdempotentConstant.ERR_CONCURRENT_PROCESSING,
          CommonConstant.STR_A_REQUEST_WITH_THIS_IDEMPOTENCY_KEY);
    }
    if (!ConstantTimeComparisonUtil.constantTimeEquals(existing.getPayloadHash(), payloadHash)) {
      throw new IdempotencyException(
          StandardHttpStatus.UNPROCESSABLE_ENTITY,
          IdempotentConstant.ERR_PAYLOAD_MISMATCH,
          CommonConstant.STR_IDEMPOTENCY_KEY_RE_USED_WITH_DIFFERE);
    }
  }

  /** Persists completed response status and payload fingerprint under bounded cache store. */
  @Override
  public void saveCompletedResponse(final IdempotentSaveRequestDto request) {
    if (Objects.isNull(request)) {
      return;
    }
    if (Objects.isNull(request.getIdempotencyKey())) {
      return;
    }
    final String payloadHash = computePayloadHash(request.getRawPayload());
    final Instant now = Instant.now();
    final long safeTtl = resolveSafeTtl(request.getTtlSeconds());
    final IdempotentRecordDto completed = IdempotentRecordDto.builder()
        .idempotencyKey(request.getIdempotencyKey()).payloadHash(payloadHash)
        .status(IdempotentConstant.STATUS_HIT).responseBody(request.getResponseBody())
        .httpStatusCode(request.getHttpStatusCode()).createdAt(now).expiresAt(now.plusSeconds(safeTtl)).build();
    cacheStore.put(request.getIdempotencyKey(), completed);
    log.debug(IdempotentConstant.LOG_REGISTER_RESPONSE, request.getIdempotencyKey(), request.getHttpStatusCode());
  }

  /** Normalizes TTL seconds to configured default when non-positive. */
  public long resolveSafeTtl(final long ttlSeconds) {
    if (ttlSeconds <= CommonConstant.ZERO) {
      return IdempotentConstant.DEFAULT_TTL_SECONDS;
    }
    return ttlSeconds;
  }

  /**
   * Computes SHA-256 fingerprint hash of input payload string.
   *
   * @param payload raw string payload
   * @return hex digest string
   */
  public String computePayloadHash(final String payload) {
    String safePayload = CommonConstant.EMPTY_STRING;
    if (Objects.nonNull(payload)) {
      safePayload = payload;
    }
    try {
      final MessageDigest md = MessageDigest.getInstance(IdempotentConstant.HASH_ALGORITHM);
      final byte[] digest = md.digest(safePayload.getBytes(StandardCharsets.UTF_8));
      return IdempotencyCacheConstant.HEX_FORMATTER.formatHex(digest);
    } catch (final NoSuchAlgorithmException ex) {
      log.error(CommonConstant.STR_FAILED_TO_COMPUTE_SHA_256_PAYLOAD_HA, ex.getMessage(), ex);
      return String.valueOf(safePayload.hashCode());
    }
  }

  /** {@inheritDoc} */
  @Override
  public boolean claimInFlightKey(final String key, final long ttlSeconds) {
    validateNonBlankKey(key);
    final String scopedKey = IdempotentConstant.PREFIX_AOP_KEY + key;
    cacheStore
        .asMap()
        .compute(scopedKey, (mapKey, existing) -> computeAopInFlightEntry(mapKey, existing, ttlSeconds));
    return true;
  }

  /** Computes an exclusive in-flight AOP lock entry inside the concurrent bucket lock. */
  public IdempotentRecordDto computeAopInFlightEntry(
      final String scopedKey, final IdempotentRecordDto existing, final long ttlSeconds) {
    final Instant now = Instant.now();
    if (isRecordStillValid(existing, now)) {
      throwAopConflictException(existing);
    }
    final long safeTtl = resolveSafeTtl(ttlSeconds);
    return IdempotentRecordDto.builder()
        .idempotencyKey(scopedKey)
        .payloadHash(scopedKey)
        .status(IdempotentConstant.STATUS_PROCESSING)
        .createdAt(now)
        .expiresAt(now.plusSeconds(safeTtl))
        .build();
  }

  /** Throws distinct 409 conflict exceptions for concurrent in-flight vs completed replays. */
  public void throwAopConflictException(final IdempotentRecordDto existing) {
    if (Objects.equals(existing.getStatus(), IdempotentConstant.STATUS_PROCESSING)) {
      throw new ConflictBusinessException(
          AopConstant.HEADER_IDEMPOTENCY_KEY, ErrorConstant.MSG_CONCURRENT_IDEMPOTENT_IN_FLIGHT);
    }
    throw new ConflictBusinessException(
        AopConstant.HEADER_IDEMPOTENCY_KEY, AopConstant.MSG_IDEMPOTENCY_CONFLICT);
  }

  /** {@inheritDoc} */
  @Override
  public void markInFlightKeyCompleted(final String key, final long ttlSeconds) {
    if (Objects.isNull(key)) {
      return;
    }
    final String scopedKey = IdempotentConstant.PREFIX_AOP_KEY + key;
    final Instant now = Instant.now();
    final long safeTtl = resolveSafeTtl(ttlSeconds);
    final IdempotentRecordDto completed = IdempotentRecordDto.builder()
        .idempotencyKey(scopedKey)
        .payloadHash(scopedKey)
        .status(IdempotentConstant.STATUS_HIT)
        .createdAt(now)
        .expiresAt(now.plusSeconds(safeTtl))
        .build();
    cacheStore.put(scopedKey, completed);
  }

  /** {@inheritDoc} */
  @Override
  public void removeInFlightKeyOnFailure(final String key) {
    if (Objects.nonNull(key)) {
      cacheStore.invalidate(IdempotentConstant.PREFIX_AOP_KEY + key);
    }
  }

  /** {@inheritDoc} */
  @Override
  public void clearAll() {
    cacheStore.invalidateAll();
  }
}
