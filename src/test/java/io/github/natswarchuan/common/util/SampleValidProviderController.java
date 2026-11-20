package io.github.natswarchuan.common.util;

import io.github.natswarchuan.core.annotation.CustomQuery;

/**
 * Valid controller test interface verifying {@link CustomQuery} with provider class without method name.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public interface SampleValidProviderController {

  /**
   * Executes custom query delegating SQL construction to a provider class.
   *
   * @return string placeholder
   */
  @CustomQuery(sqlProvider = SampleSqlProviderStub.class)
  String runDynamicProvider();

  /**
   * Executes custom query with explicit SQL string.
   *
   * @return string placeholder
   */
  @CustomQuery(value = "SELECT COUNT(1) FROM sample_table")
  String runInlineSql();
}
