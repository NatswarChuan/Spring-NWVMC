package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares a JPA entity as the runtime database source of RBAC roles.
 *
 * <p>Annotated entities are scanned automatically via {@code MethodHandle} and cached in bounded L1
 * memory with automatic invalidation on write mutations.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface SecurityRoleEntity {

  /**
   * Cache duration in seconds for loaded role-to-permission mappings.
   *
   * @return TTL in seconds (defaults to 60 seconds)
   */
  long cacheTtlSeconds() default 60L;
}
