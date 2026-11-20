package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares a JPA entity as the runtime database catalog of fine-grained RBAC permissions.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface SecurityPermissionEntity {

  /**
   * Cache duration in seconds for loaded permission definitions.
   *
   * @return TTL in seconds (defaults to 60 seconds)
   */
  long cacheTtlSeconds() default 60L;
}
