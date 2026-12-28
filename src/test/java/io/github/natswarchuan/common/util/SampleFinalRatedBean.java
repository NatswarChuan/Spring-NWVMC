package io.github.natswarchuan.common.util;

import io.github.natswarchuan.core.annotation.RateLimit;

/**
 * Top-level final bean fixture carrying {@link RateLimit} to assert fail-fast proxyability check.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
@RateLimit
public final class SampleFinalRatedBean {

  /** Sample method. */
  public void ping() {}
}
