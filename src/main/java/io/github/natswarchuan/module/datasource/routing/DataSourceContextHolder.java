package io.github.natswarchuan.module.datasource.routing;

import io.github.natswarchuan.module.datasource.constant.DataSourceConstant;
import java.util.Objects;

/**
 * Thread-local context holder managing the active database routing key.
 *
 * <p>Enables transparent primary/replica datasource selection across service,
 * repository, and dynamic controller proxy boundaries.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class DataSourceContextHolder {

  private static final ThreadLocal<String> CONTEXT = new ThreadLocal<>();

  private DataSourceContextHolder() {
    // Utility class with static accessors
  }

  /**
   * Sets the target datasource routing key for the current execution thread.
   *
   * @param dataSourceKey target datasource key (e.g. PRIMARY or REPLICA)
   */
  public static void setDataSourceKey(final String dataSourceKey) {
    CONTEXT.set(dataSourceKey);
  }

  /**
   * Retrieves the target datasource routing key for the current execution thread.
   *
   * @return active datasource key, or {@link DataSourceConstant#DATASOURCE_PRIMARY} if none set
   */
  public static String getDataSourceKey() {
    final String current = CONTEXT.get();
    if (Objects.isNull(current)) {
      return DataSourceConstant.DATASOURCE_PRIMARY;
    }
    return current;
  }

  /**
   * Checks whether the current context is routed to a read-replica datasource.
   *
   * @return {@code true} if routed to read-replica
   */
  public static boolean isReplica() {
    return Objects.equals(CONTEXT.get(), DataSourceConstant.DATASOURCE_REPLICA);
  }

  /**
   * Clears the datasource context for the current execution thread to prevent thread-pool leakage.
   */
  public static void clear() {
    CONTEXT.remove();
  }
}

