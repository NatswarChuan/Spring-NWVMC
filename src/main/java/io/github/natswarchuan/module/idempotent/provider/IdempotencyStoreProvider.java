package io.github.natswarchuan.module.idempotent.provider;

import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentSaveRequestDto;
import java.util.Objects;

/**
 * Service Provider Interface (SPI) abstracting atomic idempotency token persistence and payload
 * fingerprint validation across single-node Caffeine L1 caches or clustered Redis/database stores.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
public interface IdempotencyStoreProvider {

  /**
   * Atomically inspects or claims an in-flight slot for the given {@code idempotencyKey}.
   *
   * @param idempotencyKey unique client idempotency header token
   * @param rawPayload serialized inbound request body
   * @param ttlSeconds configured TTL window in seconds
   * @return previously completed cached response on valid replay hit, or {@code null} when this
   *     invocation has exclusively claimed fresh processing ownership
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
   * Marks an active AOP/proxy idempotency token completed for its configured TTL window.
   *
   * @param key unique idempotency key token
   * @param ttlSeconds configured TTL window in seconds
   */
  default void markInFlightKeyCompleted(final String key, final long ttlSeconds) {
    // Default no-op for minimal custom providers overriding only evaluateIdempotency/saveCompletedResponse
  }

  /**
   * Releases an in-flight AOP/proxy idempotency token when execution fails so callers can retry.
   *
   * @param key unique idempotency key token
   */
  default void removeInFlightKeyOnFailure(final String key) {
    // Default no-op for minimal custom providers
  }

  /**
   * Invalidates all cached idempotency records.
   */
  void clearAll();
}
