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
 * <p>Production distributed providers (Redis/JDBC) should override {@link
 * #claimInFlightKeyWithToken(String, long)}, {@link #markInFlightKeyCompletedWithToken(String,
 * long, String)}, and {@link #removeInFlightKeyOnFailureWithToken(String, String)} (or their
 * non-tokenized siblings) so in-flight locks transition atomically and clear immediately on
 * downstream failures.
 *
 * @author NatswarChuan
 * @version 0.1.3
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
   * Claims an atomic in-flight processing slot for AOP/proxy idempotency keys.
   *
   * @param key unique idempotency key token
   * @param ttlSeconds configured TTL window in seconds
   * @return {@code true} when claimed exclusively by the caller
   */
  default boolean claimInFlightKey(final String key, final long ttlSeconds) {
    return Objects.isNull(evaluateIdempotency(key, key, ttlSeconds));
  }

  /**
   * Claims an atomic in-flight processing slot and returns an exclusive UUIDv7 fencing claim token
   * identifying ownership of this execution slot.
   *
   * @param key unique idempotency key token
   * @param ttlSeconds configured TTL window in seconds
   * @return exclusive UUIDv7 claim token when acquired, or {@code null} when already active
   */
  default String claimInFlightKeyWithToken(final String key, final long ttlSeconds) {
    if (!claimInFlightKey(key, ttlSeconds)) {
      return null;
    }
    return IdempotentClaimFencingUtil.generateClaimToken();
  }

  /**
   * Marks an active AOP/proxy idempotency token completed for its configured TTL window.
   *
   * <p>Default delegates to {@link #saveCompletedResponse(IdempotentSaveRequestDto)} so minimal
   * custom providers implementing only the three core SPI methods cleanly transition entries out of
   * {@code PROCESSING}.
   *
   * @param key unique idempotency key token
   * @param ttlSeconds configured TTL window in seconds
   */
  default void markInFlightKeyCompleted(final String key, final long ttlSeconds) {
    saveCompletedResponse(
        IdempotentSaveRequestDto.builder()
            .idempotencyKey(key)
            .rawPayload(key)
            .httpStatusCode(StandardHttpStatus.OK.value())
            .ttlSeconds(ttlSeconds)
            .build());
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
    markInFlightKeyCompleted(key, ttlSeconds);
  }

  /**
   * Releases an in-flight AOP/proxy idempotency token when execution fails so callers can retry.
   *
   * <p>Production distributed (Redis/JDBC) {@link IdempotencyStoreProvider} implementations MUST
   * override this method (or {@link #removeInFlightKeyOnFailureWithToken(String, String)}) so
   * failed requests release keys immediately instead of blocking retries until TTL expiration.
   *
   * @param key unique idempotency key token
   */
  default void removeInFlightKeyOnFailure(final String key) {
    // Production providers override to delete failed in-flight entries immediately
  }

  /**
   * Conditionally releases an in-flight AOP/proxy idempotency token on failure only when the
   * stored claim matches {@code claimToken}, preventing stale executions from deleting reclaimed locks.
   *
   * @param key unique idempotency key token
   * @param claimToken exclusive UUIDv7 claim token returned by {@link #claimInFlightKeyWithToken}
   */
  default void removeInFlightKeyOnFailureWithToken(final String key, final String claimToken) {
    removeInFlightKeyOnFailure(key);
  }

  /** Invalidates all cached idempotency records. */
  void clearAll();
}
