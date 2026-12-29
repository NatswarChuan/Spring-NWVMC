package io.github.natswarchuan.module.idempotent.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.ConstantTimeComparisonUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;
import io.github.natswarchuan.module.idempotent.dto.IdempotentCompletionRequestDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import java.time.Instant;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure stateless UUIDv7 claim-fencing utility preventing late or stale in-flight executions from
 * overwriting or evicting newer idempotency claims after expiry reclamation.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-08
 */
@Slf4j
public final class IdempotentClaimFencingUtil {

  private IdempotentClaimFencingUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves the updated completed record atomically inside Caffeine's bucket lock, refusing to
   * clobber an active entry owned by a different claimer or differing payload fingerprint.
   *
   * @param existing prior entry in cache store (nullable)
   * @param completed newly finished record with {@code HIT} status
   * @param now evaluation instant (nullable)
   * @return updated completed record, or preserved {@code existing} when fenced out
   */
  public static IdempotentRecordDto applyFencedCompletion(
      final IdempotentRecordDto existing, final IdempotentRecordDto completed, final Instant now) {
    if (Objects.isNull(existing)) {
      return completed;
    }
    if (Objects.isNull(now)) {
      return existing;
    }
    if (Objects.isNull(existing.getExpiresAt())) {
      return completed;
    }
    if (now.isAfter(existing.getExpiresAt())) {
      return completed;
    }
    if (isSameExecutionOwner(existing, completed)) {
      return completed;
    }
    log.warn(IdempotentConstant.LOG_WARN_IN_FLIGHT_CLAIM_LOST, existing.getIdempotencyKey());
    return existing;
  }

  /**
   * Checks whether {@code existing} matches the same payload hash and strictly equal non-null
   * fencing claim tokens, permitting safe transition from {@code PROCESSING} to {@code HIT}.
   *
   * @param existing existing cache record
   * @param completed candidate completion record
   * @return {@code true} when payload hash and fencing claim token both match strictly
   */
  public static boolean isSameExecutionOwner(
      final IdempotentRecordDto existing, final IdempotentRecordDto completed) {
    if (!ConstantTimeComparisonUtil.constantTimeEquals(
        existing.getPayloadHash(), completed.getPayloadHash())) {
      return false;
    }
    if (Objects.isNull(existing.getClaimToken())) {
      return Objects.isNull(completed.getClaimToken());
    }
    if (Objects.isNull(completed.getClaimToken())) {
      return false;
    }
    return ConstantTimeComparisonUtil.constantTimeEquals(
        existing.getClaimToken(), completed.getClaimToken());
  }

  /**
   * Mints a new UUIDv7 fencing token for exclusive in-flight idempotency ownership.
   *
   * @return newly minted UUIDv7 token string
   */
  public static String generateClaimToken() {
    return UuidUtil.generateUuidV7().toString();
  }

  /**
   * Transitions an in-flight AOP lock entry to {@code HIT} cleanly when the caller holds the
   * active claim token.
   *
   * @param request fenced completion descriptor carrying caller claim token
   * @return completed record or preserved conflicting entry when fenced out
   */
  public static IdempotentRecordDto completeAopEntryIfOwned(
      final IdempotentCompletionRequestDto request) {
    final Instant now = Instant.now();
    final IdempotentRecordDto completed =
        IdempotentRecordDto.builder()
            .idempotencyKey(request.getScopedKey())
            .payloadHash(request.getScopedKey())
            .status(IdempotentConstant.STATUS_HIT)
            .createdAt(now)
            .expiresAt(now.plusSeconds(request.getSafeTtl()))
            .claimToken(request.getCallerClaimToken())
            .build();
    return applyFencedCompletion(request.getExisting(), completed, now);
  }

  /**
   * Evaluates conditional eviction inside a concurrent cache bucket compute-if-present callback so
   * stale failed threads cannot delete an active entry reclaimed by a newer execution owner.
   *
   * @param existing live cached entry
   * @param callerClaimToken UUIDv7 claim token held by failing caller (nullable for unfenced legacy)
   * @return {@code null} to evict matching entry, or {@code existing} to preserve newer owner
   */
  public static IdempotentRecordDto resolveFailureEviction(
      final IdempotentRecordDto existing, final String callerClaimToken) {
    log.debug(LogConstant.START_METHOD, IdempotentConstant.OP_FENCED_FAILURE_EVICTION);
    try {
      if (Objects.isNull(existing)) {
        return null;
      }
      if (Objects.isNull(existing.getClaimToken())) {
        return null;
      }
      if (Objects.isNull(callerClaimToken)) {
        log.warn(IdempotentConstant.LOG_WARN_IN_FLIGHT_CLAIM_LOST, existing.getIdempotencyKey());
        return existing;
      }
      if (ConstantTimeComparisonUtil.constantTimeEquals(
          existing.getClaimToken(), callerClaimToken)) {
        return null;
      }
      log.warn(IdempotentConstant.LOG_WARN_IN_FLIGHT_CLAIM_LOST, existing.getIdempotencyKey());
      return existing;
    } finally {
      log.debug(LogConstant.FINISH_METHOD, IdempotentConstant.OP_FENCED_FAILURE_EVICTION);
    }
  }
}
