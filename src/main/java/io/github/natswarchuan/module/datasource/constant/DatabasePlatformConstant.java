package io.github.natswarchuan.module.datasource.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining supported database platforms, cluster identifiers, and routing keys.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class DatabasePlatformConstant {

  private DatabasePlatformConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Platform identifier for PostgreSQL relational database. */
  public static final String PLATFORM_POSTGRESQL = "POSTGRESQL";

  /** Platform identifier for MySQL relational database. */
  public static final String PLATFORM_MYSQL = "MYSQL";

  /** Platform identifier for Oracle enterprise database. */
  public static final String PLATFORM_ORACLE = "ORACLE";

  /** Platform identifier for H2 in-memory/embedded database. */
  public static final String PLATFORM_H2 = "H2";

  /** Platform identifier for Redis in-memory key-value data store. */
  public static final String PLATFORM_REDIS = "REDIS";

  /** Platform identifier for MongoDB document NoSQL store. */
  public static final String PLATFORM_MONGODB = "MONGODB";

  /** Standard primary master cluster identifier. */
  public static final String CLUSTER_PRIMARY = "PRIMARY";

  /** Standard read-replica cluster identifier. */
  public static final String CLUSTER_REPLICA = "REPLICA";

  /** Isolated financial ledger database cluster identifier. */
  public static final String CLUSTER_FINANCE = "FINANCE_CLUSTER";

  /** High-throughput analytics database cluster identifier. */
  public static final String CLUSTER_ANALYTICS = "ANALYTICS_CLUSTER";

  /** Immutable audit log database cluster identifier. */
  public static final String CLUSTER_AUDIT = "AUDIT_CLUSTER";

  /** Status indicating database cluster is online and reachable. */
  public static final String STATUS_UP = "UP";

  /** Status indicating database cluster is degraded or unreachable. */
  public static final String STATUS_DOWN = "DOWN";

  /** System monitoring endpoint exposing database cluster health and statistics. */
  public static final String PATH_DATABASE_HEALTH = "/api/v1/system/databases";

  /** Log message starting database cluster health check. */
  public static final String LOG_START_HEALTH_CHECK = "Starting multi-platform database cluster health check";

  /** Log message finishing database cluster health check. */
  public static final String LOG_FINISH_HEALTH_CHECK = "Finished database cluster health check. Inspected {} clusters";
}

