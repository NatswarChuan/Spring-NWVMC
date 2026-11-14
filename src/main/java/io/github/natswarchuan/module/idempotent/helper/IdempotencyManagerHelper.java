package io.github.natswarchuan.module.idempotent.helper;

import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;
import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import io.github.natswarchuan.module.idempotent.exception.IdempotencyException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper class orchestrating distributed idempotency locks, payload hashing,
 * and caching of completed API responses.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@AutoComponent
@Slf4j
public final class IdempotencyManagerHelper {

  private final ConcurrentMap<String, IdempotentRecordDto> cacheStore = new ConcurrentHashMap<>();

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
      final String idempotencyKey,
      final String rawPayload,
      final long ttlSeconds) {
    log.info(IdempotentConstant.LOG_START_CHECK, idempotencyKey);

    if (Objects.isNull(idempotencyKey)) {
      throw new IdempotencyException(
          StandardHttpStatus.BAD_REQUEST,
          IdempotentConstant.ERR_KEY_MISSING,
          "Idempotency-Key header is required"
      );
    }

    if (idempotencyKey.isBlank()) {
      throw new IdempotencyException(
          StandardHttpStatus.BAD_REQUEST,
          IdempotentConstant.ERR_KEY_MISSING,
          "Idempotency-Key header cannot be blank"
      );
    }

    String payloadHash = computePayloadHash(rawPayload);
    Instant now = Instant.now();

    IdempotentRecordDto existing = cacheStore.get(idempotencyKey);
    if (Objects.nonNull(existing)) {
      // Check for expiration
      if (now.isAfter(existing.getExpiresAt())) {
        cacheStore.remove(idempotencyKey);
        existing = null;
      }
    }

    if (Objects.nonNull(existing)) {
      // Check if concurrent request is currently processing this key
      if (IdempotentConstant.STATUS_PROCESSING.equals(existing.getStatus())) {
        throw new IdempotencyException(
            StandardHttpStatus.CONFLICT,
            IdempotentConstant.ERR_CONCURRENT_PROCESSING,
            "A request with this idempotency key is actively being processed"
        );
      }

      // Check for mismatched payload hash on duplicate submission
      if (!existing.getPayloadHash().equals(payloadHash)) {
        throw new IdempotencyException(
            StandardHttpStatus.UNPROCESSABLE_ENTITY,
            IdempotentConstant.ERR_PAYLOAD_MISMATCH,
            "Idempotency key re-used with different request payload"
        );
      }

      log.info(IdempotentConstant.LOG_HIT_CACHED, idempotencyKey);
      return existing;
    }

    // Register initial processing lock
    long safeTtl = ttlSeconds;
    if (safeTtl <= 0) {
      safeTtl = IdempotentConstant.DEFAULT_TTL_SECONDS;
    }

    IdempotentRecordDto processingRecord = IdempotentRecordDto.builder()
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
   * Saves completed response payload and status code, releasing the processing lock.
   *
   * @param idempotencyKey client token
   * @param rawPayload serialized request body
   * @param responseBody completed result object
   * @param httpStatusCode response HTTP status
   * @param ttlSeconds validity duration
   */
  public void saveCompletedResponse(
      final String idempotencyKey,
      final String rawPayload,
      final Object responseBody,
      final int httpStatusCode,
      final long ttlSeconds) {
    if (Objects.isNull(idempotencyKey)) {
      return;
    }

    String payloadHash = computePayloadHash(rawPayload);
    Instant now = Instant.now();
    long safeTtl = ttlSeconds;
    if (safeTtl <= 0) {
      safeTtl = IdempotentConstant.DEFAULT_TTL_SECONDS;
    }

    IdempotentRecordDto completed = IdempotentRecordDto.builder()
        .idempotencyKey(idempotencyKey)
        .payloadHash(payloadHash)
        .status(IdempotentConstant.STATUS_HIT)
        .responseBody(responseBody)
        .httpStatusCode(httpStatusCode)
        .createdAt(now)
        .expiresAt(now.plusSeconds(safeTtl))
        .build();

    cacheStore.put(idempotencyKey, completed);
    log.info(IdempotentConstant.LOG_REGISTER_RESPONSE, idempotencyKey, httpStatusCode);
  }

  /**
   * Computes SHA-256 fingerprint hash of input payload string.
   *
   * @param payload raw string payload
   * @return hex digest string
   */
  public String computePayloadHash(final String payload) {
    String safePayload = "";
    if (Objects.nonNull(payload)) {
      safePayload = payload;
    }

    try {
      MessageDigest md = MessageDigest.getInstance(IdempotentConstant.HASH_ALGORITHM);
      byte[] digest = md.digest(safePayload.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException ex) {
      log.error("Failed to compute SHA-256 payload hash: {}", ex.getMessage());
      return String.valueOf(safePayload.hashCode());
    }
  }

  /**
   * Clears all cache entries (for testing).
   */
  public void clearAll() {
    cacheStore.clear();
  }
}

