package io.github.natswarchuan.module.datasource.helper;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.module.datasource.annotation.TargetDatabasePlatform;
import io.github.natswarchuan.module.datasource.constant.DatabasePlatformConstant;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Resolver determining database routing keys dynamically based on active tenant context and annotations.
 *
 * <p>Enables multi-tenant database isolation where each enterprise tenant connects to their dedicated
 * database cluster while gracefully falling back to the primary cluster for unassigned tenants.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class TenantDatabaseRoutingResolverHelper {

  private final MultiPlatformDataSourceRegistryHelper registryHelper;

  /**
   * Resolves the appropriate database cluster lookup key for the given entity and method execution context.
   *
   * @param targetClass target entity or service class
   * @param method invoked method descriptor
   * @return resolved database cluster routing key
   */
  public String resolveClusterLookupKey(final Class<?> targetClass, final Method method) {
    final String tenantCluster = resolveActiveTenantClusterKey();
    if (Objects.nonNull(tenantCluster)) {
      return tenantCluster;
    }
    final String methodCluster = resolveMethodClusterKey(method);
    if (Objects.nonNull(methodCluster)) {
      return methodCluster;
    }
    final String classCluster = resolveClassClusterKey(targetClass);
    if (Objects.nonNull(classCluster)) {
      return classCluster;
    }
    return DatabasePlatformConstant.CLUSTER_PRIMARY;
  }

  /**
   * Resolves a registered tenant database cluster key from the current tenant context.
   *
   * @return registered tenant cluster key or {@code null}
   */
  public String resolveActiveTenantClusterKey() {
    final String tenantId = TenantContextHolder.getTenantId();
    if (Objects.isNull(tenantId)) {
      return null;
    }
    final String tenantClusterKey = CommonConstant.STR_TENANT + tenantId;
    if (registryHelper.isClusterRegistered(tenantClusterKey)) {
      return tenantClusterKey;
    }
    return null;
  }

  /**
   * Resolves cluster key from method-level {@link TargetDatabasePlatform} annotation.
   *
   * @param method invoked method descriptor
   * @return cluster key or {@code null}
   */
  public String resolveMethodClusterKey(final Method method) {
    if (Objects.isNull(method)) {
      return null;
    }
    final TargetDatabasePlatform methodAnnotation = method.getAnnotation(TargetDatabasePlatform.class);
    if (Objects.isNull(methodAnnotation)) {
      return null;
    }
    return methodAnnotation.cluster();
  }

  /**
   * Resolves cluster key from class-level {@link TargetDatabasePlatform} annotation.
   *
   * @param targetClass target entity or service class
   * @return cluster key or {@code null}
   */
  public String resolveClassClusterKey(final Class<?> targetClass) {
    if (Objects.isNull(targetClass)) {
      return null;
    }
    final TargetDatabasePlatform classAnnotation =
        targetClass.getAnnotation(TargetDatabasePlatform.class);
    if (Objects.isNull(classAnnotation)) {
      return null;
    }
    return classAnnotation.cluster();
  }
}

