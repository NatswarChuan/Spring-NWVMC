package io.github.natswarchuan.module.datasource.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.datasource.constant.DatabasePlatformConstant;
import io.github.natswarchuan.module.datasource.dto.DatabaseClusterMetadataDto;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Registry component managing dynamic multi-platform database clusters and health telemetry.
 *
 * <p>Enables applications to register, inspect, and route connections across heterogeneous
 * database platforms (PostgreSQL, MySQL, Oracle, H2, MongoDB, Redis) at runtime.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class MultiPlatformDataSourceRegistryHelper {

  private final Map<String, DataSource> dataSourceRegistry = new ConcurrentHashMap<>();
  private final Map<String, DatabaseClusterMetadataDto> metadataRegistry = new ConcurrentHashMap<>();

  /**
   * Registers a new database cluster from an immutable {@link
   * io.github.natswarchuan.module.datasource.dto.DataSourceClusterRegistrationDto}.
   *
   * @param request cluster registration descriptor
   */
  public void registerCluster(
      final io.github.natswarchuan.module.datasource.dto.DataSourceClusterRegistrationDto request) {
    Objects.requireNonNull(request);
    final String clusterKey = Objects.requireNonNull(request.getClusterKey());
    final DataSource dataSource = Objects.requireNonNull(request.getDataSource());
    final String platform = Objects.requireNonNull(request.getPlatform());
    final boolean readOnly = request.isReadOnly();

    dataSourceRegistry.put(clusterKey, dataSource);
    final DatabaseClusterMetadataDto metadata = DatabaseClusterMetadataDto.builder()
        .clusterKey(clusterKey)
        .platform(platform)
        .readOnly(readOnly)
        .status(DatabasePlatformConstant.STATUS_UP)
        .latencyMs(0L)
        .activeConnections(1)
        .build();
    metadataRegistry.put(clusterKey, metadata);
    log.info(CommonConstant.STR_REGISTERED_DATABASE_CLUSTER_KEY_PLAT, clusterKey, platform, readOnly);
  }

  /**
   * Removes a registered database cluster from the active routing registry.
   *
   * @param clusterKey unique cluster identifier
   */
  public void deregisterCluster(final String clusterKey) {
    if (Objects.isNull(clusterKey)) {
      return;
    }
    dataSourceRegistry.remove(clusterKey);
    metadataRegistry.remove(clusterKey);
    log.info(CommonConstant.STR_DEREGISTERED_DATABASE_CLUSTER_KEY, clusterKey);
  }

  /**
   * Retrieves the DataSource associated with the specified cluster key.
   *
   * @param clusterKey cluster identifier
   * @return DataSource or null if not registered
   */
  public DataSource getDataSource(final String clusterKey) {
    if (Objects.isNull(clusterKey)) {
      return null;
    }
    return dataSourceRegistry.get(clusterKey);
  }

  /**
   * Checks whether a specific cluster key is registered and available.
   *
   * @param clusterKey cluster identifier
   * @return true if cluster exists
   */
  public boolean isClusterRegistered(final String clusterKey) {
    if (Objects.isNull(clusterKey)) {
      return false;
    }
    return dataSourceRegistry.containsKey(clusterKey);
  }

  /**
   * Returns metadata snapshots for all currently registered database clusters.
   *
   * @return list of cluster metadata objects
   */
  public List<DatabaseClusterMetadataDto> getAllClusterMetadata() {
    return new ArrayList<>(metadataRegistry.values());
  }

  /**
   * Pings all registered clusters and returns their updated health metadata.
   *
   * @return list of inspected cluster metadata
   */
  public List<DatabaseClusterMetadataDto> checkClusterHealth() {
    final List<DatabaseClusterMetadataDto> results = new ArrayList<>();
    for (final String clusterKey : dataSourceRegistry.keySet()) {
      final DatabaseClusterMetadataDto meta = inspectClusterHealth(clusterKey);
      if (Objects.nonNull(meta)) {
        results.add(meta);
      }
    }
    return results;
  }

  /**
   * Probes database connectivity for a specific cluster and updates its latency and status.
   *
   * @param clusterKey cluster identifier
   * @return updated cluster metadata
   */
  public DatabaseClusterMetadataDto inspectClusterHealth(final String clusterKey) {
    final DataSource ds = getDataSource(clusterKey);
    final DatabaseClusterMetadataDto meta = metadataRegistry.get(clusterKey);
    if (Objects.isNull(ds)) {
      return null;
    }
    if (Objects.isNull(meta)) {
      return null;
    }

    final long start = System.currentTimeMillis();
    try (final Connection conn = ds.getConnection();
         final Statement stmt = conn.createStatement()) {
      stmt.execute(CommonConstant.STR_SELECT_1);
      final long latency = System.currentTimeMillis() - start;
      meta.setStatus(DatabasePlatformConstant.STATUS_UP);
      meta.setLatencyMs(latency);
    } catch (final Exception ex) {
      meta.setStatus(DatabasePlatformConstant.STATUS_DOWN);
      meta.setLatencyMs(-1L);
      log.warn(CommonConstant.STR_CLUSTER_HEALTH_CHECK_FAILED_FOR, clusterKey, ex.getMessage(), ex);
    }
    return meta;
  }
}

