package io.github.natswarchuan.module.datasource.context;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.module.datasource.constant.DataSourceConstant;
import java.util.Objects;

/**
 * Thread-local context holder managing the active database routing key.
 *
 * <p>Enables transparent primary/replica datasource selection across service,
 * repository, and dynamic controller proxy boundaries.
 *
 * <p><strong>Virtual-Thread Note:</strong> Backed by a {@link ThreadLocal}. Child virtual threads
 * or async tasks spawned directly outside {@code VirtualThreadTaskDecoratorHelper} do not inherit
 * the routing key automatically; wrap async delegates with {@code VirtualThreadTaskDecoratorHelper}
 * to propagate and clear keys safely without leakage.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-11-07
 */
public final class DataSourceContextHolder {

  private DataSourceContextHolder() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Sets the target datasource routing key for the current execution thread.
   *
   * @param dataSourceKey target datasource key (e.g. PRIMARY or REPLICA)
   */
  public static void setDataSourceKey(final String dataSourceKey) {
    ReflectionCacheConstant.DATASOURCE_CONTEXT.set(dataSourceKey);
  }

  /**
   * Retrieves the target datasource routing key for the current execution thread.
   *
   * @return active datasource key, or {@link DataSourceConstant#DATASOURCE_PRIMARY} if none set
   */
  public static String getDataSourceKey() {
    final String current = ReflectionCacheConstant.DATASOURCE_CONTEXT.get();
    if (Objects.isNull(current)) {
      return DataSourceConstant.DATASOURCE_PRIMARY;
    }
    return current;
  }

  /**
   * Returns the raw thread-local datasource routing key without defaulting, so outer scopes can
   * invoke {@link #clear()} cleanly upon unwind.
   *
   * @return explicitly bound routing key or {@code null} when unset
   */
  public static String peekDataSourceKey() {
    return ReflectionCacheConstant.DATASOURCE_CONTEXT.get();
  }

  /**
   * Checks whether the current context is routed to a read-replica datasource.
   *
   * @return {@code true} if routed to read-replica
   */
  public static boolean isReplica() {
    return Objects.equals(
        ReflectionCacheConstant.DATASOURCE_CONTEXT.get(), DataSourceConstant.DATASOURCE_REPLICA);
  }

  /**
   * Clears the datasource context for the current execution thread to prevent thread-pool leakage.
   */
  public static void clear() {
    ReflectionCacheConstant.DATASOURCE_CONTEXT.remove();
  }
}

