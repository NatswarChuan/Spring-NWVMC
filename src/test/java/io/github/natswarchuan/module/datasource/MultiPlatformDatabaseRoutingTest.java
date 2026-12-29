package io.github.natswarchuan.module.datasource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.module.datasource.annotation.TargetDatabasePlatform;
import io.github.natswarchuan.module.datasource.constant.DatabasePlatformConstant;
import io.github.natswarchuan.module.datasource.controller.MultiDatabaseHealthCheckController;
import io.github.natswarchuan.module.datasource.dto.DatabaseClusterMetadataDto;
import io.github.natswarchuan.module.datasource.dto.DataSourceClusterRegistrationDto;
import io.github.natswarchuan.module.datasource.helper.MultiPlatformDataSourceRegistryHelper;
import io.github.natswarchuan.module.datasource.helper.TenantDatabaseRoutingResolverHelper;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.lang.reflect.Method;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Unit tests verifying multi-platform database cluster registration, tenant routing, and health telemetry.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class MultiPlatformDatabaseRoutingTest {

  public MultiPlatformDataSourceRegistryHelper registryHelper;
  public TenantDatabaseRoutingResolverHelper tenantResolver;
  public MultiDatabaseHealthCheckController controller;

  @BeforeEach
  public void setUp() {
    registryHelper = new MultiPlatformDataSourceRegistryHelper();
    tenantResolver = new TenantDatabaseRoutingResolverHelper(registryHelper);
    controller = new MultiDatabaseHealthCheckController(registryHelper);
    TenantContextHolder.clear();
  }

  @AfterEach
  public void tearDown() {
    TenantContextHolder.clear();
  }

  @Test
  @DisplayName("registerCluster should register DataSource and provide cluster metadata")
  public void testRegisterAndRetrieveCluster() {
    final DataSource mockDs = mock(DataSource.class);
    registryHelper.registerCluster(
        DataSourceClusterRegistrationDto.builder()
            .clusterKey(DatabasePlatformConstant.CLUSTER_FINANCE)
            .dataSource(mockDs)
            .platform(DatabasePlatformConstant.PLATFORM_POSTGRESQL)
            .readOnly(false)
            .build());

    assertThat(registryHelper.isClusterRegistered(DatabasePlatformConstant.CLUSTER_FINANCE)).isTrue();
    assertThat(registryHelper.getDataSource(DatabasePlatformConstant.CLUSTER_FINANCE)).isSameAs(mockDs);

    final List<DatabaseClusterMetadataDto> clusters = registryHelper.getAllClusterMetadata();
    assertThat(clusters).hasSize(1);
    assertThat(clusters.get(0).getClusterKey()).isEqualTo(DatabasePlatformConstant.CLUSTER_FINANCE);
    assertThat(clusters.get(0).getPlatform()).isEqualTo(DatabasePlatformConstant.PLATFORM_POSTGRESQL);

    registryHelper.deregisterCluster(DatabasePlatformConstant.CLUSTER_FINANCE);
    assertThat(registryHelper.isClusterRegistered(DatabasePlatformConstant.CLUSTER_FINANCE)).isFalse();
  }

  @Test
  @DisplayName("resolveClusterLookupKey should resolve tenant cluster when registered")
  public void testTenantRouting() {
    final DataSource tenantDs = mock(DataSource.class);
    registryHelper.registerCluster(
        DataSourceClusterRegistrationDto.builder()
            .clusterKey("TENANT_tenant-gold-01")
            .dataSource(tenantDs)
            .platform(DatabasePlatformConstant.PLATFORM_MYSQL)
            .readOnly(false)
            .build());

    TenantContextHolder.setTenantId("tenant-gold-01");
    final String resolvedKey = tenantResolver.resolveClusterLookupKey(null, null);
    assertThat(resolvedKey).isEqualTo("TENANT_tenant-gold-01");

    TenantContextHolder.setTenantId("unknown-tenant");
    final String fallbackKey = tenantResolver.resolveClusterLookupKey(null, null);
    assertThat(fallbackKey).isEqualTo(DatabasePlatformConstant.CLUSTER_PRIMARY);
  }

  @Test
  @DisplayName("resolveClusterLookupKey should resolve annotation cluster from class or method")
  public void testAnnotationRouting() throws Exception {
    final Method testMethod = AnnotatedSampleService.class.getMethod("financeQuery");
    final String resolvedKey = tenantResolver.resolveClusterLookupKey(AnnotatedSampleService.class, testMethod);
    assertThat(resolvedKey).isEqualTo(DatabasePlatformConstant.CLUSTER_FINANCE);
  }

  @Test
  @DisplayName("controller should return cluster list wrapped in ApiResponse")
  public void testControllerHealthCheck() {
    final DataSource primaryDs = mock(DataSource.class);
    registryHelper.registerCluster(
        DataSourceClusterRegistrationDto.builder()
            .clusterKey(DatabasePlatformConstant.CLUSTER_PRIMARY)
            .dataSource(primaryDs)
            .platform(DatabasePlatformConstant.PLATFORM_H2)
            .readOnly(false)
            .build());

    final ApiResponse<List<DatabaseClusterMetadataDto>> resp = controller.getDatabaseClustersHealth();
    assertThat(resp).isNotNull();
    assertThat(resp.getData()).hasSize(1);
    assertThat(resp.getData().get(0).getClusterKey()).isEqualTo(DatabasePlatformConstant.CLUSTER_PRIMARY);
  }

}

