package io.github.natswarchuan.module.datasource.constant;

/**
 * Constants governing dynamic multi-datasource routing, primary/replica sharding,
 * and data tier isolation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class DataSourceConstant {

  /** Routing key identifier for primary (write / master) datasource. */
  public static final String DATASOURCE_PRIMARY = "PRIMARY";

  /** Routing key identifier for read-replica datasource. */
  public static final String DATASOURCE_REPLICA = "REPLICA";

  /** Configuration property prefix for framework routing datasource. */
  public static final String CONFIG_PREFIX_ROUTING_DATASOURCE = "framework.datasource.routing";

  /** Default pool name suffix for primary datasource. */
  public static final String SUFFIX_PRIMARY_POOL = "-PrimaryPool";

  /** Default pool name suffix for replica datasource. */
  public static final String SUFFIX_REPLICA_POOL = "-ReplicaPool";

  private DataSourceConstant() {
    throw new UnsupportedOperationException(
        io.github.natswarchuan.common.constant.CommonConstant.MSG_UTILITY_CLASS);
  }
}

