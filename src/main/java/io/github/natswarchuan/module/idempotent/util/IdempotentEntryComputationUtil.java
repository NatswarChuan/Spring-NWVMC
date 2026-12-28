package io.github.natswarchuan.module.idempotent.util;

import io.github.natswarchuan.common.constant.AopConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.util.ConstantTimeComparisonUtil;
import io.github.natswarchuan.exception.ConflictBusinessException;
import io.github.natswarchuan.module.idempotent.constant.IdempotencyCacheConstant;
import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;
import io.github.natswarchuan.module.idempotent.dto.IdempotentAopClaimRequestDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentEntryComputeRequestDto;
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
 * Pure Java stateless utility performing idempotency entry computation, payload SHA-256 hashing,
 * expiration validation, and conflict enforcement for {@link
 * io.github.natswarchuan.module.idempotent.helper.IdempotencyManagerHelper}.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Slf4j
public final class IdempotentEntryComputationUtil {

  private IdempotentEntryComputationUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Validates that incoming idempotency header key is neither null nor blank.
   *
   * @param idempotencyKey client idempotency key
   * @throws IdempotencyException when {@code idempotencyKey} is missing or blank
   */
  public static void validateNonBlankKey(final String idempotencyKey) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_VALIDATE_NON_BLANK_KEY);
    try {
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
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_VALIDATE_NON_BLANK_KEY);
    }
  }

  /**
   * Computes non-blocking concurrent bucket transition via {@link IdempotentClaimFencingUtil}.
   *
   * @param request encapsulated bucket computation input
   * @return updated or cached record stored inside bucket
   */
  public static IdempotentRecordDto computeNextIdempotencyEntry(
      final IdempotentEntryComputeRequestDto request) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_COMPUTE_NEXT_ENTRY);
    try {
      if (isRecordStillValid(request.getExisting(), request.getNow())) {
        validateExistingRecordConflict(request.getPayloadHash(), request.getExisting());
        request.getHitHolder().set(request.getExisting());
        return request.getExisting();
      }
      return IdempotentRecordDto.builder()
          .idempotencyKey(request.getKey())
          .payloadHash(request.getPayloadHash())
          .status(IdempotentConstant.STATUS_PROCESSING)
          .createdAt(request.getNow())
          .expiresAt(request.getNow().plusSeconds(request.getSafeTtl()))
          .claimToken(IdempotentClaimFencingUtil.generateClaimToken())
          .build();
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_COMPUTE_NEXT_ENTRY);
    }
  }

  /**
   * Checks whether a cached record exists, carries a non-null deadline, and has not expired.
   *
   * @param existing existing cached record
   * @param now current UTC instant
   * @return {@code true} when still valid
   */
  public static boolean isRecordStillValid(final IdempotentRecordDto existing, final Instant now) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_IS_RECORD_VALID);
    try {
      if (Objects.isNull(existing)) {
        return false;
      }
      if (Objects.isNull(existing.getExpiresAt())) {
        return false;
      }
      return !now.isAfter(existing.getExpiresAt());
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_IS_RECORD_VALID);
    }
  }

  /**
   * Validates concurrent in-flight lock and payload integrity against existing record.
   *
   * @param payloadHash incoming SHA-256 digest
   * @param existing active cached entry
   * @throws IdempotencyException when existing entry is still in flight or payload hash differs
   */
  public static void validateExistingRecordConflict(
      final String payloadHash, final IdempotentRecordDto existing) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_VALIDATE_EXISTING_CONFLICT);
    try {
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
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_VALIDATE_EXISTING_CONFLICT);
    }
  }

  /**
   * Normalizes TTL seconds to configured default when non-positive.
   *
   * @param ttlSeconds configured TTL in seconds
   * @return positive safe TTL in seconds
   */
  public static long resolveSafeTtl(final long ttlSeconds) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_RESOLVE_SAFE_TTL);
    try {
      if (ttlSeconds <= CommonConstant.ZERO) {
        return IdempotentConstant.DEFAULT_TTL_SECONDS;
      }
      return ttlSeconds;
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_RESOLVE_SAFE_TTL);
    }
  }

  /**
   * Computes SHA-256 fingerprint hash of input payload string.
   *
   * @param payload raw string payload
   * @return hex digest string
   */
  public static String computePayloadHash(final String payload) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_COMPUTE_PAYLOAD_HASH);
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
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_COMPUTE_PAYLOAD_HASH);
    }
  }

  /**
   * Computes a completed {@link IdempotentRecordDto} fenced by active claim ownership.
   *
   * @param key normalized idempotency key
   * @param request completed save request metadata
   * @param existing prior record in cache bucket (nullable)
   * @return fenced completion record to store
   */
  public static IdempotentRecordDto buildCompletedRecordEntry(
      final String key,
      final IdempotentSaveRequestDto request,
      final IdempotentRecordDto existing) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_BUILD_COMPLETED_RECORD);
    final Instant now = Instant.now();
    final long safeTtl = resolveSafeTtl(request.getTtlSeconds());
    final String payloadHash = computePayloadHash(request.getRawPayload());
    final IdempotentRecordDto candidate =
        IdempotentRecordDto.builder()
            .idempotencyKey(key)
            .payloadHash(payloadHash)
            .status(IdempotentConstant.STATUS_HIT)
            .responseBody(request.getResponseBody())
            .httpStatusCode(request.getHttpStatusCode())
            .createdAt(now)
            .expiresAt(now.plusSeconds(safeTtl))
            .claimToken(request.getClaimToken())
            .build();
    final IdempotentRecordDto resolved =
        IdempotentClaimFencingUtil.applyFencedCompletion(existing, candidate, now);
    log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_BUILD_COMPLETED_RECORD);
    return resolved;
  }

  /**
   * Computes an exclusive in-flight AOP lock entry inside the concurrent bucket lock.
   *
   * @param scopedKey namespaced key
   * @param existing active cached entry or {@code null}
   * @param ttlSeconds configured TTL in seconds
   * @return fresh processing entry
   * @throws ConflictBusinessException when key is already in flight or already completed in TTL
   */
  public static IdempotentRecordDto computeAopInFlightEntry(
      final String scopedKey, final IdempotentRecordDto existing, final long ttlSeconds) {
    return computeAopInFlightEntry(
        IdempotentAopClaimRequestDto.builder()
            .scopedKey(scopedKey)
            .existing(existing)
            .ttlSeconds(ttlSeconds)
            .mintedClaimToken(IdempotentClaimFencingUtil.generateClaimToken())
            .build());
  }

  /**
   * Computes an exclusive in-flight AOP lock entry carrying an explicit caller UUIDv7 claim token.
   *
   * @param request encapsulated claim parameters and minted token
   * @return fresh processing entry bound to {@link IdempotentAopClaimRequestDto#getMintedClaimToken()}
   * @throws ConflictBusinessException when key is already in flight or already completed in TTL
   */
  public static IdempotentRecordDto computeAopInFlightEntry(
      final IdempotentAopClaimRequestDto request) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_COMPUTE_AOP_ENTRY);
    try {
      final Instant now = Instant.now();
      if (isRecordStillValid(request.getExisting(), now)) {
        throwAopConflictException(request.getExisting());
      }
      final long safeTtl = resolveSafeTtl(request.getTtlSeconds());
      String claimToken = request.getMintedClaimToken();
      if (Objects.isNull(claimToken)) {
        claimToken = IdempotentClaimFencingUtil.generateClaimToken();
      }
      return IdempotentRecordDto.builder()
          .idempotencyKey(request.getScopedKey())
          .payloadHash(request.getScopedKey())
          .status(IdempotentConstant.STATUS_PROCESSING)
          .createdAt(now)
          .expiresAt(now.plusSeconds(safeTtl))
          .claimToken(claimToken)
          .build();
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_COMPUTE_AOP_ENTRY);
    }
  }

  /**
   * Throws distinct 409 conflict exceptions for concurrent in-flight vs completed replays.
   *
   * @param existing existing conflicting entry
   * @throws ConflictBusinessException always raised for active or completed conflicting entries
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_DEPRECATION)
  public static void throwAopConflictException(final IdempotentRecordDto existing) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_THROW_AOP_CONFLICT);
    log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_THROW_AOP_CONFLICT);
    if (Objects.equals(existing.getStatus(), IdempotentConstant.STATUS_PROCESSING)) {
      throw new ConflictBusinessException(
          ErrorConstant.ERR_CONCURRENT_IDEMPOTENT_IN_FLIGHT,
          AopConstant.HEADER_IDEMPOTENCY_KEY,
          ErrorConstant.MSG_CONCURRENT_IDEMPOTENT_IN_FLIGHT);
    }
    throw new ConflictBusinessException(
        ErrorConstant.ERR_IDEMPOTENCY_CONFLICT,
        AopConstant.HEADER_IDEMPOTENCY_KEY,
        AopConstant.MSG_IDEMPOTENCY_CONFLICT);
  }
}
