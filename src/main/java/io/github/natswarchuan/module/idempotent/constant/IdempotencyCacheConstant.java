package io.github.natswarchuan.module.idempotent.constant;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.HexFormat;

/**
 * Bounded cache capacity and pre-allocated formatter constants for idempotency management.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class IdempotencyCacheConstant {

  private IdempotencyCacheConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Maximum number of in-memory idempotency keys retained in Caffeine L1 cache. */
  public static final long MAX_CACHE_ENTRIES = 10000L;

  /** Shared immutable {@link HexFormat} instance avoiding per-request allocations. */
  public static final HexFormat HEX_FORMATTER = HexFormat.of();
}

