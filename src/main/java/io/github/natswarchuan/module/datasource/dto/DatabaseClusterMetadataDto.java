package io.github.natswarchuan.module.datasource.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data Transfer Object representing the operational metadata and health state of a database cluster.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class DatabaseClusterMetadataDto {

  /** Unique cluster or shard identifier key. */
  private String clusterKey;

  /** Database platform type (POSTGRESQL, MYSQL, ORACLE, H2, REDIS, MONGODB). */
  private String platform;

  /** Whether this cluster serves read-only queries. */
  private boolean readOnly;

  /** Current health status of the database connection (UP, DOWN). */
  private String status;

  /** Observed connection latency in milliseconds. */
  private long latencyMs;

  /** Total active connections allocated in the connection pool. */
  private int activeConnections;
}

