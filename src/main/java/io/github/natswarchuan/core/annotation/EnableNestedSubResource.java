package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative annotation to explicitly enable Nested Sub-Resource traversal on an entity or controller.
 *
 * <p>In enterprise schemas with 100+ interconnected tables, nested sub-resources are disabled
 * by default to eliminate redundant wildcard routes and avoid routing overhead.
 * Applying this annotation selectively activates {@code /{id}/**} navigation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Documented
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface EnableNestedSubResource {

  /**
   * Optional whitelist of target child entity classes permitted for nested navigation.
   * If empty, all mapped relationship targets on this entity are permitted.
   *
   * @return array of allowed child entity classes
   */
  Class<?>[] targetEntities() default {};

  /**
   * Optional whitelist of relationship field names permitted for navigation (e.g. {@code {"items", "category"}}).
   * If empty, all relational associations are navigable.
   *
   * @return array of permitted relationship names
   */
  String[] allowedRelationships() default {};
}

