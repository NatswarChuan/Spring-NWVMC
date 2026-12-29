package io.github.natswarchuan.core.customsql.util;

import io.github.natswarchuan.common.constant.CacheConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.MultiTenant;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.core.customsql.constant.CustomSqlConstant;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.cache.bridge.SpringCacheManagerBridge;
import io.github.natswarchuan.module.security.context.TenantContextHolder;
import java.util.Map;
import java.util.Objects;

/**
 * Pure stateless helper enforcing {@code @MultiTenant} guards and entity-scoped cache eviction for
 * modifying {@code @CustomQuery} operations.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class CustomSqlSecurityAndCacheUtil {

  private CustomSqlSecurityAndCacheUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Guards modifying {@code @CustomQuery} on {@code @MultiTenant} entities against cross-tenant writes. */
  public static void assertModifyingTenantGuard(
      final Class<?> owningEntity, final String sql, final Map<String, Object> paramMap) {
    if (Objects.isNull(owningEntity)) {
      return;
    }
    if (!owningEntity.isAnnotationPresent(MultiTenant.class)) {
      return;
    }
    if (SecurityRuntimeBridge.getCurrentAuthorities()
        .contains(CustomSqlConstant.ROLE_SUPER_ADMIN)) {
      return;
    }
    if (Objects.isNull(paramMap)) {
      throw new AccessDeniedBusinessException(
          CommonConstant.FIELD_METHOD, CustomSqlConstant.MSG_MODIFYING_TENANT_REQUIRED);
    }
    if (!TenantContextHolder.isTenantBound()) {
      throw new AccessDeniedBusinessException(
          CommonConstant.FIELD_METHOD, CustomSqlConstant.MSG_MODIFYING_TENANT_REQUIRED);
    }
    final String activeTenant = TenantContextHolder.getTenantId();
    if (Objects.isNull(activeTenant)) {
      throw new AccessDeniedBusinessException(
          CommonConstant.FIELD_METHOD, CustomSqlConstant.MSG_MODIFYING_TENANT_REQUIRED);
    }
    if (activeTenant.isBlank()) {
      throw new AccessDeniedBusinessException(
          CommonConstant.FIELD_METHOD, CustomSqlConstant.MSG_MODIFYING_TENANT_REQUIRED);
    }
    if (!CustomSqlParameterParserUtil.containsNamedParameter(
        sql, CustomSqlConstant.PARAM_TENANT_ID)) {
      throw new AccessDeniedBusinessException(
          CommonConstant.FIELD_METHOD, CustomSqlConstant.MSG_MODIFYING_TENANT_REQUIRED);
    }
    final Object suppliedTenant = paramMap.get(CustomSqlConstant.PARAM_TENANT_ID);
    if (Objects.isNull(suppliedTenant)) {
      throw new AccessDeniedBusinessException(
          CommonConstant.FIELD_METHOD, CustomSqlConstant.MSG_MODIFYING_TENANT_REQUIRED);
    }
    if (!Objects.equals(String.valueOf(suppliedTenant), activeTenant)) {
      throw new AccessDeniedBusinessException(
          CommonConstant.FIELD_METHOD, CustomSqlConstant.MSG_MODIFYING_TENANT_REQUIRED);
    }
  }

  /** Scopes cache eviction to owning entity + active tenant when resolvable, else {@code allEntries}. */
  public static void evictEntityCacheAfterModifying(
      final RuntimeContext frameworkContext, final Class<?> owningEntity) {
    final Object cacheMgr = SpringCacheManagerBridge.resolveCacheManager(frameworkContext);
    if (Objects.isNull(cacheMgr)) {
      return;
    }
    final String entityPrefix = resolveCacheEntityPrefix(owningEntity);
    final String tenantPrefix = resolveActiveTenantPrefix();
    final boolean clearAll = entityPrefix.isEmpty();
    final String spec =
        clearAll
            + CommonConstant.PIPE_SEPARATOR
            + CacheConstant.CACHE_ENTITY_BY_ID
            + CommonConstant.PIPE_SEPARATOR
            + tenantPrefix
            + CommonConstant.PIPE_SEPARATOR
            + entityPrefix;
    SpringCacheManagerBridge.evictViaSpringCache(cacheMgr, spec);
  }

  /** Builds entity-scoped cache key prefix or empty string for multi-table native SQL. */
  public static String resolveCacheEntityPrefix(final Class<?> owningEntity) {
    if (Objects.isNull(owningEntity)) {
      return CommonConstant.EMPTY_STRING;
    }
    return owningEntity.getName() + CommonConstant.COLON_SEPARATOR;
  }

  /** Returns active bound tenant prefix for cache eviction scoping. */
  public static String resolveActiveTenantPrefix() {
    if (!TenantContextHolder.isTenantBound()) {
      return CommonConstant.EMPTY_STRING;
    }
    final String tenant = TenantContextHolder.getTenantId();
    if (Objects.isNull(tenant)) {
      return CommonConstant.EMPTY_STRING;
    }
    return tenant;
  }
}
