package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.module.lock.provider.DistributedLockProvider;

/**
 * Top-level stub {@link DistributedLockProvider} verifying host SPI bean precedence in {@link
 * PureJavaBeanRegistrarBridgeHelperTest}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class CustomSpiLockProviderStub implements DistributedLockProvider {

  @Override
  public boolean tryAcquireLock(final String lockKey, final long waitMs, final long leaseMs) {
    return true;
  }

  @Override
  public void releaseLock(final String lockKey) {
    // No-op stub
  }

  @Override
  public boolean isLocked(final String lockKey) {
    return false;
  }
}
