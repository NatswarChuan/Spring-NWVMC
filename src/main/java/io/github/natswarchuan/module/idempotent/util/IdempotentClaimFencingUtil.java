package io.github.natswarchuan.module.idempotent.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ConstantTimeComparisonUtil;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.module.idempotent.constant.IdempotentConstant;
import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import java.time.Instant;
import java.util.Objects;

/**
 * Pure stateless UUIDv7 claim-fencing utility preventing late or stale in-flight executions from
 * overwriting newer idempotency claims after expiry reclamation.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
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
   * @param now evaluation instant
   * @return updated completed record, or preserved {@code existing} when fenced out
   */
  public static IdempotentRecordDto applyFencedCompletion(
      final IdempotentRecordDto existing, final IdempotentRecordDto completed, final Instant now) {
    if (Objects.isNull(existing)) {
      return completed;
    }
    if (now.isAfter(existing.getExpiresAt())) {
      return completed;
    }
    if (isSameExecutionOwner(existing, completed)) {
      return completed;
    }
    return existing;
  }

  /**
   * Checks whether {@code existing} matches the same payload hash (and claim token when both carry
   * tokens), permitting safe transition from {@code PROCESSING} to {@code HIT}.
   */
  public static boolean isSameExecutionOwner(
      final IdempotentRecordDto existing, final IdempotentRecordDto completed) {
    if (!ConstantTimeComparisonUtil.constantTimeEquals(
        existing.getPayloadHash(), completed.getPayloadHash())) {
      return false;
    }
    if (Objects.isNull(existing.getClaimToken())) {
      return true;
    }
    if (Objects.isNull(completed.getClaimToken())) {
      return true;
    }
    return Objects.equals(existing.getClaimToken(), completed.getClaimToken());
  }

  /** Mints a new UUIDv7 fencing token for exclusive in-flight idempotency ownership. */
  public static String generateClaimToken() {
    return UuidUtil.generateUuidV7().toString();
  }

  /**
   * Transitions an in-flight AOP lock entry to {@code HIT} cleanly when matching active claim.
   *
   * @param scopedKey prefixed AOP idempotency key
   * @param existing current cached entry
   * @param safeTtl resolved positive TTL in seconds
   * @return completed record or preserved conflicting entry
   */
  public static IdempotentRecordDto completeAopEntryIfOwned(
      final String scopedKey, final IdempotentRecordDto existing, final long safeTtl) {
    final Instant now = Instant.now();
    final IdempotentRecordDto completed =
        IdempotentRecordDto.builder()
            .idempotencyKey(scopedKey)
            .payloadHash(scopedKey)
            .status(IdempotentConstant.STATUS_HIT)
            .createdAt(now)
            .expiresAt(now.plusSeconds(safeTtl))
            .claimToken(resolvePreservedClaimToken(existing))
            .build();
    return applyFencedCompletion(existing, completed, now);
  }

  /** Preserves an existing claim token across status transition when present. */
  public static String resolvePreservedClaimToken(final IdempotentRecordDto existing) {
    if (Objects.isNull(existing)) {
      return generateClaimToken();
    }
    if (Objects.nonNull(existing.getClaimToken())) {
      return existing.getClaimToken();
    }
    return generateClaimToken();
  }
}
