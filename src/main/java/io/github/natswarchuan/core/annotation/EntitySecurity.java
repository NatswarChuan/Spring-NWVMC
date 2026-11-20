package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative Role-Based and Row-Level Access Control (RBAC &amp; RLS) specification
 * for JPA entities and dynamic proxy controllers.
 *
 * <p>Seamlessly coordinates with Spring Security 6, JWT principal extraction and
 * dynamic query specification generation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Target({ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface EntitySecurity {

  /**
   * Roles authorized to perform read operations (GET, find, count, metadata, export).
   *
   * @return array of required role names
   * @author NatswarChuan
   */
  String[] readRoles() default {};

  /**
   * Roles authorized to perform write and modification operations (POST, PUT, PATCH, upsert, transition).
   *
   * @return array of required role names
   * @author NatswarChuan
   */
  String[] writeRoles() default {};

  /**
   * Roles authorized to perform deletion operations (DELETE, deleteById, deleteBatch).
   *
   * @return array of required role names
   * @author NatswarChuan
   */
  String[] deleteRoles() default {};

  /**
   * Allows public unauthenticated access if set to {@code true}.
   *
   * @return {@code true} if public access is permitted
   * @author NatswarChuan
   */
  boolean permitAll() default false;

  /**
   * Entity field name representing record ownership (e.g. {@code createdBy} or {@code ownerId})
   * for automatic Row-Level Security filtering.
   *
   * @return name of the owner attribute, or empty string if row-level security is disabled
   * @author NatswarChuan
   */
  String ownerField() default "";

  /**
   * Roles exempt from Row-Level Security ownership filtering (e.g. administrators).
   *
   * @return array of bypass role names
   * @author NatswarChuan
   */
  String[] bypassOwnerRoles() default {"ROLE_ADMIN", "ROLE_SUPER_ADMIN"};

  /**
   * Fine-grained database-backed permission codes granting access alongside roles.
   *
   * @return array of permission codes (e.g. {@code PRODUCT:READ})
   * @author NatswarChuan
   */
  String[] permissions() default {};
}
