package io.github.natswarchuan.fixture;

import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentSaveRequestDto;
import io.github.natswarchuan.module.idempotent.provider.IdempotencyStoreProvider;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Minimal 3-method {@link IdempotencyStoreProvider} SPI fixture verifying that overriding only
 * {@code evaluateIdempotency}, {@code saveCompletedResponse}, and {@code clearAll} transitions
 * keys cleanly out of {@code PROCESSING} via default {@code markInFlightKeyCompleted}.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-14
 */
public final class RecordingMinimalIdempotencySpiProvider implements IdempotencyStoreProvider {

  private final Map<String, IdempotentSaveRequestDto> saved = new ConcurrentHashMap<>();
  private final AtomicInteger saveInvocations = new AtomicInteger();

  @Override
  public IdempotentRecordDto evaluateIdempotency(
      final String idempotencyKey, final String rawPayload, final long ttlSeconds) {
    final IdempotentSaveRequestDto completed = saved.get(idempotencyKey);
    if (Objects.isNull(completed)) {
      return null;
    }
    return IdempotentRecordDto.builder()
        .idempotencyKey(idempotencyKey)
        .httpStatusCode(completed.getHttpStatusCode())
        .build();
  }

  @Override
  public void saveCompletedResponse(final IdempotentSaveRequestDto request) {
    saveInvocations.incrementAndGet();
    if (Objects.nonNull(request)) {
      saved.put(request.getIdempotencyKey(), request);
    }
  }

  @Override
  public void removeInFlightKeyOnFailureWithToken(final String key, final String claimToken) {
    saved.remove(key);
  }

  @Override
  public void clearAll() {
    saved.clear();
  }

  /**
   * Returns total count of {@link #saveCompletedResponse} invocations observed.
   *
   * @return invocation count
   */
  public int getSaveInvocations() {
    return saveInvocations.get();
  }

  /**
   * Returns saved completion request for {@code key} or {@code null}.
   *
   * @param key idempotency key
   * @return saved metadata or {@code null}
   */
  public IdempotentSaveRequestDto getSavedRequest(final String key) {
    return saved.get(key);
  }
}
