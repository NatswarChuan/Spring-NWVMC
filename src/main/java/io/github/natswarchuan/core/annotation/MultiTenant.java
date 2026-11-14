package io.github.natswarchuan.core.annotation;

import io.github.natswarchuan.module.security.constant.TenantConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks an entity as a multi-tenant resource, enabling automatic tenant-aware query filtering
 * and injection across all dynamic controller proxies.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface MultiTenant {

  /**
   * Name of the persistent field storing the tenant identifier on this entity.
   *
   * @return entity property name (default: "tenantId")
   */
  String tenantField() default TenantConstant.DEFAULT_TENANT_FIELD;

  /**
   * List of administrative roles permitted to bypass tenant isolation to query across tenants.
   *
   * @return bypass roles array
   */
  String[] bypassTenantRoles() default {"ROLE_SUPER_ADMIN"};
}

