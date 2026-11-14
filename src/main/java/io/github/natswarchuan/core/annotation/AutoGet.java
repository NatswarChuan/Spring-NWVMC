package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Pure Java GET endpoint annotation replacing {@code @GetMapping}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoGet {

  /**
   * The primary mapping URL path.
   *
   * @return path string or empty
   */
  String value() default "";

  /**
   * Supported produces MIME types.
   *
   * @return array of media types
   */
  String[] produces() default {};
}
