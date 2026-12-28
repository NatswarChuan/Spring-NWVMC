package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * automatically generates string path than thien SEO (URL Slug, automatically khu dau tieng Viet and ky tu dac biet)
 * from a field source (vi du: {@code title} or {@code name}) if field is annotated with multing de trong.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoSlug {

  /**
   * field name source on cung entity dung de tao string Slug (vi du: {@code "title"}).
   *
   * @return field name source
   */
  String sourceField();

  /**
   * Optional flag requesting deterministic suffix deduplication when colliding slugs exist.
   *
   * @return {@code true} to append numeric suffixes on collision (default {@code false})
   */
  boolean unique() default false;
}

