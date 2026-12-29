package io.github.natswarchuan.module.datasource.dto;

import javax.sql.DataSource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Immutable Builder DTO registering a database cluster inside {@code
 * MultiPlatformDataSourceRegistryHelper} without exceeding the 3-parameter limit.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class DataSourceClusterRegistrationDto {

  /** Unique logical cluster key (for example {@code PRIMARY} or {@code READ_REPLICA}). */
  private String clusterKey;

  /** Configured JDBC {@link DataSource}. */
  private DataSource dataSource;

  /** Database engine platform label (for example {@code POSTGRESQL}, {@code MYSQL}, {@code H2}). */
  private String platform;

  /** Indicates whether the cluster serves read-only replica queries. */
  private boolean readOnly;
}
