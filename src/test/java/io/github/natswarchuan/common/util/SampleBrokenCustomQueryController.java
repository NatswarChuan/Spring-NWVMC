package io.github.natswarchuan.common.util;

import io.github.natswarchuan.core.annotation.CustomQuery;

/**
 * Invalid controller test fixture declaring empty {@link CustomQuery} metadata without SQL or provider.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public interface SampleBrokenCustomQueryController {

  /**
   * Declares invalid {@code @CustomQuery} missing both SQL value and SQL provider class.
   *
   * @return empty placeholder
   */
  @CustomQuery
  String brokenCustomQuery();
}
