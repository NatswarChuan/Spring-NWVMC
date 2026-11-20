package io.github.natswarchuan.common.util;

import io.github.natswarchuan.core.annotation.CustomQuery;

/**
 * Invalid controller test fixture referencing a non-existent {@code providerMethod}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public interface SampleBrokenProviderMethodController {

  /**
   * Declares invalid {@code providerMethod} missing on provider class.
   *
   * @return empty placeholder
   */
  @CustomQuery(sqlProvider = SampleSqlProviderStub.class, providerMethod = "doesNotExistMethod")
  String brokenProviderMethod();
}
