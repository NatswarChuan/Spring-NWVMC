package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.module.idempotent.dto.IdempotentRecordDto;
import io.github.natswarchuan.module.idempotent.dto.IdempotentSaveRequestDto;
import io.github.natswarchuan.module.idempotent.provider.IdempotencyStoreProvider;

/**
 * Top-level stub {@link IdempotencyStoreProvider} verifying host SPI bean precedence in {@link
 * PureJavaBeanRegistrarBridgeHelperTest}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class CustomSpiIdempotencyProviderStub implements IdempotencyStoreProvider {

  @Override
  public IdempotentRecordDto evaluateIdempotency(
      final String idempotencyKey, final String rawPayload, final long ttlSeconds) {
    return null;
  }

  @Override
  public void saveCompletedResponse(final IdempotentSaveRequestDto request) {
    // No-op stub
  }

  @Override
  public void removeInFlightKeyOnFailureWithToken(final String key, final String claimToken) {
    // No-op stub
  }

  @Override
  public void clearAll() {
    // No-op stub
  }
}
