package io.github.natswarchuan.core.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * automatically generates code identifier business (vi du: {@code ORD-0192F0A1}, {@code EMP-0192F0A1})
 * when create or clone entity if field is annotated with multing de trong.
 * @author NatswarChuan
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AutoCode {

  /**
   * prefix of code identifier business (vi du: {@code "ORD-"}, {@code "EMP-"}).
   *
   * @return string prefix
   * @author NatswarChuan
   */
  String prefix();
}

