package io.github.natswarchuan.module.idempotent.helper;


import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.util.ConstantTimeComparisonUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.idempotent.constant.IdempotencyCacheConstant;
import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;
import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentSaveRequestDto;
import io.github.natswarchuan.module.idempotent.exception.IdempotencyException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper class orchestrating distributed idempotency locks, payload hashing,
 * and bounded Caffeine L1 caching of completed API responses.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@AutoComponent
@Slf4j
public final class IdempotencyManagerHelper {

  private final Cache<String, IdempotentRecordDto> cacheStore =
      Caffeine.newBuilder().maximumSize(IdempotencyCacheConstant.MAX_CACHE_ENTRIES).build();

  /**
   * Evaluates incoming idempotency key and payload hash.
   *
   * @param idempotencyKey unique client token
   * @param rawPayload serialized request body
   * @param ttlSeconds TTL in seconds
   * @return cached {@link IdempotentRecordDto} if hit, or null if fresh execution is permitted
   * @throws IdempotencyException on concurrency conflict or payload mismatch
   */
  public IdempotentRecordDto evaluateIdempotency(
      final String idempotencyKey, final String rawPayload, final long ttlSeconds) {
    log.debug(IdempotentConstant.LOG_START_CHECK, idempotencyKey);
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

    final String payloadHash = computePayloadHash(rawPayload);
    final Instant now = Instant.now();
    final IdempotentRecordDto existing = resolveActiveExistingRecord(idempotencyKey, now);
    if (Objects.nonNull(existing)) {
      validateExistingRecordConflict(idempotencyKey, payloadHash, existing);
      log.debug(IdempotentConstant.LOG_HIT_CACHED, idempotencyKey);
      return existing;
    }

    final long safeTtl = resolveSafeTtl(ttlSeconds);
    final IdempotentRecordDto processingRecord =
        IdempotentRecordDto.builder()
            .idempotencyKey(idempotencyKey)
            .payloadHash(payloadHash)
            .status(IdempotentConstant.STATUS_PROCESSING)
            .createdAt(now)
            .expiresAt(now.plusSeconds(safeTtl))
            .build();
    cacheStore.put(idempotencyKey, processingRecord);
    return null;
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

  /**
   * Saves completed response payload and status code, releasing the processing lock.
   *
   * @param request immutable completed execution metadata descriptor
   */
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
    final IdempotentRecordDto completed =
        IdempotentRecordDto.builder()
            .idempotencyKey(request.getIdempotencyKey())
            .payloadHash(payloadHash)
            .status(IdempotentConstant.STATUS_HIT)
            .responseBody(request.getResponseBody())
            .httpStatusCode(request.getHttpStatusCode())
            .createdAt(now)
            .expiresAt(now.plusSeconds(safeTtl))
            .build();
    cacheStore.put(request.getIdempotencyKey(), completed);
    log.debug(
        IdempotentConstant.LOG_REGISTER_RESPONSE,
        request.getIdempotencyKey(),
        request.getHttpStatusCode());
  }

  /**
   * Normalizes TTL seconds to configured default when non-positive.
   *
   * @param ttlSeconds requested TTL duration
   * @return validated positive TTL duration in seconds
   */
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
      log.error(CommonConstant.STR_FAILED_TO_COMPUTE_SHA_256_PAYLOAD_HA, ex.getMessage());
      return String.valueOf(safePayload.hashCode());
    }
  }

  /**
   * Clears all cache entries (for testing).
   */
  public void clearAll() {
    cacheStore.invalidateAll();
  }
}

