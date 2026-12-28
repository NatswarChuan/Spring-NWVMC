package io.github.natswarchuan.module.datasource.routing;



import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import io.github.natswarchuan.common.constant.LogConstant;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java dynamic routing {@link DataSource} delegating connection requests
 * to either Primary (master) or Replica based on {@link DataSourceContextHolder}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public class DynamicRoutingDataSource implements DataSource {

  private Map<Object, DataSource> targetDataSources = new ConcurrentHashMap<>();
  private DataSource defaultTargetDataSource;
  private PrintWriter logWriter;
  private int loginTimeout = 0;

  /**
   * Sets the map of target datasources keyed by routing lookup key.
   *
   * @param targetDataSources map of target datasources
   */
  public void setTargetDataSources(final Map<Object, Object> targetDataSources) {
    final Map<Object, DataSource> concurrentTargets = new ConcurrentHashMap<>();
    populateTargetDataSources(concurrentTargets, targetDataSources);
    this.targetDataSources = concurrentTargets;
  }

  /** Copies entries whose values are {@link DataSource} instances into the concurrent map. */
  public void populateTargetDataSources(
      final Map<Object, DataSource> destination, final Map<Object, Object> source) {
    if (Objects.isNull(source)) {
      return;
    }
    for (final Map.Entry<Object, Object> entry : source.entrySet()) {
      if (entry.getValue() instanceof DataSource ds) {
        destination.put(entry.getKey(), ds);
      }
    }
  }

  /**
   * Registers a single target entry if its value is a {@link DataSource} instance.
   *
   * @param key routing lookup key
   * @param value candidate datasource value
   */
  public void registerDataSourceEntry(final Object key, final Object value) {
    if (value instanceof DataSource ds) {
      this.targetDataSources.put(key, ds);
    }
  }

  /**
   * Sets default target datasource when lookup key is absent.
   *
   * @param defaultTargetDataSource default datasource
   */
  public void setDefaultTargetDataSource(final Object defaultTargetDataSource) {
    if (defaultTargetDataSource instanceof DataSource ds) {
      this.defaultTargetDataSource = ds;
    }
  }

  /**
   * Resolves the current lookup key identifying the target datasource.
   *
   * @return active datasource key from thread-local context
   */
  public Object determineCurrentLookupKey() {
    final String lookupKey = DataSourceContextHolder.getDataSourceKey();
    log.debug(LogConstant.START_METHOD_WITH_PARAM, CommonConstant.STR_DETERMINE_CURRENT_LOOKUP_KEY, lookupKey);
    return lookupKey;
  }

  /**
   * Resolves the active target datasource.
   *
   * @return resolved DataSource
   * @throws SQLException if target datasource cannot be resolved
   */
  public DataSource determineTargetDataSource() throws SQLException {
    final Object lookupKey = determineCurrentLookupKey();
    DataSource dataSource = null;
    if (Objects.nonNull(lookupKey)) {
      dataSource = targetDataSources.get(lookupKey);
    }
    if (Objects.isNull(dataSource)) {
      dataSource = defaultTargetDataSource;
    }
    if (Objects.isNull(dataSource)) {
      throw new SQLException(CommonConstant.STR_CANNOT_DETERMINE_TARGET_DATA_SOURCE + lookupKey + CommonConstant.STR_SYMBOL_11);
    }
    return dataSource;
  }

  @Override
  public Connection getConnection() throws SQLException {
    return determineTargetDataSource().getConnection();
  }

  @Override
  public Connection getConnection(final String username, final String password) throws SQLException {
    return determineTargetDataSource().getConnection(username, password);
  }

  @Override
  public PrintWriter getLogWriter() {
    return this.logWriter;
  }

  @Override
  public void setLogWriter(final PrintWriter out) {
    this.logWriter = out;
  }

  @Override
  public void setLoginTimeout(final int seconds) {
    this.loginTimeout = seconds;
  }

  @Override
  public int getLoginTimeout() {
    return this.loginTimeout;
  }

  @Override
  public Logger getParentLogger() throws SQLFeatureNotSupportedException {
    return Logger.getLogger(Logger.GLOBAL_LOGGER_NAME);
  }

  @Override
  public <T> T unwrap(final Class<T> iface) throws SQLException {
    if (iface.isInstance(this)) {
      return iface.cast(this);
    }
    return determineTargetDataSource().unwrap(iface);
  }

  @Override
  public boolean isWrapperFor(final Class<?> iface) throws SQLException {
    if (iface.isInstance(this)) {
      return true;
    }
    return determineTargetDataSource().isWrapperFor(iface);
  }
}
