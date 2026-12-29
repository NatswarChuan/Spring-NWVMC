package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.module.lock.dto.LockAcquireRequestDto;
import io.github.natswarchuan.module.lock.provider.DistributedLockProvider;

/**
 * Top-level stub {@link DistributedLockProvider} verifying host SPI bean precedence in {@link
 * PureJavaBeanRegistrarBridgeHelperTest}.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-03
 */
public class CustomSpiLockProviderStub implements DistributedLockProvider {

  @Override
  public boolean tryAcquireLockWithToken(final LockAcquireRequestDto request) {
    return true;
  }

  @Override
  public void releaseLockWithToken(final String lockKey, final String ownerToken) {
    // No-op stub
  }

  @Override
  public boolean isLocked(final String lockKey) {
    return false;
  }
}
