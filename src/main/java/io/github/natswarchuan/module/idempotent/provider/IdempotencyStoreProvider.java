package io.github.natswarchuan.module.idempotent.provider;

import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentSaveRequestDto;
import io.github.natswarchuan.module.idempotent.util.IdempotentClaimFencingUtil;
import java.util.Objects;

/**
 * Service Provider Interface (SPI) abstracting atomic idempotency token persistence and payload
 * fingerprint validation across single-node Caffeine L1 caches or clustered Redis/database stores.
 *
 * <p>Production distributed providers (Redis/JDBC) implement the strictly fenced token methods
 * {@link #claimInFlightKeyWithToken(String, long)}, {@link #markInFlightKeyCompletedWithToken(String,
 * long, String)}, and {@link #removeInFlightKeyOnFailureWithToken(String, String)} so in-flight
 * locks transition atomically and clear immediately on downstream failures.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-11-20
 */
public interface IdempotencyStoreProvider {

  /**
   * Atomically inspects or claims an in-flight slot for the given {@code idempotencyKey}.
   *
   * @param idempotencyKey unique client idempotency header token
   * @param rawPayload serialized inbound request body
   * @param ttlSeconds configured TTL window in seconds
   * @return existing record metadata on duplicate key conflict (triggers HTTP 409 Conflict — no
   *     cached response body replay), or {@code null} when this invocation has exclusively claimed
   *     fresh processing ownership
   */
  IdempotentRecordDto evaluateIdempotency(
      String idempotencyKey, String rawPayload, long ttlSeconds);

  /**
   * Persists the completed execution response under {@code idempotencyKey}, releasing the
   * in-flight processing lock.
   *
   * @param request immutable completion payload descriptor
   */
  void saveCompletedResponse(IdempotentSaveRequestDto request);

  /**
   * Claims an atomic in-flight processing slot and returns an exclusive UUIDv7 fencing claim token
   * identifying ownership of this execution slot.
   *
   * @param key unique idempotency key token
   * @param ttlSeconds configured TTL window in seconds
   * @return exclusive UUIDv7 claim token when acquired, or {@code null} when already active
   */
  default String claimInFlightKeyWithToken(final String key, final long ttlSeconds) {
    if (Objects.nonNull(evaluateIdempotency(key, key, ttlSeconds))) {
      return null;
    }
    return IdempotentClaimFencingUtil.generateClaimToken();
  }

  /**
   * Marks an active AOP/proxy idempotency token completed only when owned by {@code claimToken}.
   *
   * @param key unique idempotency key token
   * @param ttlSeconds configured TTL window in seconds
   * @param claimToken exclusive UUIDv7 claim token returned by {@link #claimInFlightKeyWithToken}
   */
  default void markInFlightKeyCompletedWithToken(
      final String key, final long ttlSeconds, final String claimToken) {
    saveCompletedResponse(
        IdempotentSaveRequestDto.builder()
            .idempotencyKey(key)
            .rawPayload(key)
            .httpStatusCode(StandardHttpStatus.OK.value())
            .ttlSeconds(ttlSeconds)
            .claimToken(claimToken)
            .build());
  }

  /**
   * Conditionally releases an in-flight AOP/proxy idempotency token on failure only when the
   * stored claim matches {@code claimToken}, preventing stale executions from deleting reclaimed locks.
   *
   * @param key unique idempotency key token
   * @param claimToken exclusive UUIDv7 claim token returned by {@link #claimInFlightKeyWithToken}
   */
  void removeInFlightKeyOnFailureWithToken(String key, String claimToken);

  /** Invalidates all cached idempotency records. */
  void clearAll();
}
