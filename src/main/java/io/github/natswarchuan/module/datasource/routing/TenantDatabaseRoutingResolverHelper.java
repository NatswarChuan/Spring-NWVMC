package io.github.natswarchuan.module.datasource.routing;

import io.github.natswarchuan.module.datasource.annotation.TargetDatabasePlatform;
import io.github.natswarchuan.module.datasource.constant.DatabasePlatformConstant;
import io.github.natswarchuan.module.security.tenant.TenantContextHolder;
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
    final String tenantId = TenantContextHolder.getTenantId();
    if (Objects.nonNull(tenantId)) {
      final String tenantClusterKey = "TENANT_" + tenantId;
      if (registryHelper.isClusterRegistered(tenantClusterKey)) {
        return tenantClusterKey;
      }
    }

    if (Objects.nonNull(method)) {
      final TargetDatabasePlatform methodAnnotation = method.getAnnotation(TargetDatabasePlatform.class);
      if (Objects.nonNull(methodAnnotation)) {
        return methodAnnotation.cluster();
      }
    }

    if (Objects.nonNull(targetClass)) {
      final TargetDatabasePlatform classAnnotation = targetClass.getAnnotation(TargetDatabasePlatform.class);
      if (Objects.nonNull(classAnnotation)) {
        return classAnnotation.cluster();
      }
    }

    return DatabasePlatformConstant.CLUSTER_PRIMARY;
  }
}

