package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.core.provider.RateLimiterProvider;

/**
 * Top-level stub {@link RateLimiterProvider} verifying host SPI bean precedence in {@link
 * PureJavaBeanRegistrarBridgeHelperTest}.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
public class CustomSpiRateLimiterStub implements RateLimiterProvider {

  @Override
  public int checkAndConsume(
      final String partitionKey, final int maxRequests, final int windowSeconds) {
    return maxRequests - 1;
  }

  @Override
  public void resetKey(final String partitionKey) {
    // No-op stub
  }
}
