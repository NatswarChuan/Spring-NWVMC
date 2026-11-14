package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Pure Java PATCH endpoint annotation replacing {@code @PatchMapping}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoPatch {

  /**
   * The primary mapping URL path.
   *
   * @return path string or empty
   */
  String value() default "";

  /**
   * Consumed request MIME types.
   *
   * @return array of media types
   */
  String[] consumes() default {};

  /**
   * Produced response MIME types.
   *
   * @return array of media types
   */
  String[] produces() default {};
}
