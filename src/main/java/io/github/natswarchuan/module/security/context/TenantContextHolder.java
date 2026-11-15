package io.github.natswarchuan.module.security.context;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.module.security.constant.TenantConstant;
import java.util.Objects;

/**
 * Thread-local context holder managing the active tenant identifier for the current execution thread.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class TenantContextHolder {

  private TenantContextHolder() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Sets the current tenant identifier for this execution thread.
   *
   * @param tenantId tenant identifier
   */
  public static void setTenantId(final String tenantId) {
    ReflectionCacheConstant.CURRENT_TENANT_CONTEXT.set(tenantId);
  }

  /**
   * Retrieves the active tenant identifier.
   *
   * @return active tenant id, or {@link TenantConstant#DEFAULT_TENANT_ID} if none set
   */
  public static String getTenantId() {
    final String current = ReflectionCacheConstant.CURRENT_TENANT_CONTEXT.get();
    if (Objects.isNull(current)) {
      return TenantConstant.DEFAULT_TENANT_ID;
    }
    return current;
  }

  /**
   * Checks whether a specific non-default tenant context is actively bound.
   *
   * @return {@code true} if non-default tenant active
   */
  public static boolean isTenantBound() {
    final String current = ReflectionCacheConstant.CURRENT_TENANT_CONTEXT.get();
    if (Objects.isNull(current)) {
      return false;
    }
    return !current.isBlank();
  }

  /**
   * Clears the active tenant context to prevent ThreadLocal contamination.
   */
  public static void clear() {
    ReflectionCacheConstant.CURRENT_TENANT_CONTEXT.remove();
  }
}

