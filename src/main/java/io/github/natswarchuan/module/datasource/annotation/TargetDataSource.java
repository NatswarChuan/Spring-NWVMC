package io.github.natswarchuan.module.datasource.annotation;

import io.github.natswarchuan.module.datasource.constant.DataSourceConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative annotation specifying target datasource routing key for a method or class.
 *
 * <p>When omitted, methods marked with {@code @Transactional(readOnly = true)} automatically
 * route to {@link DataSourceConstant#DATASOURCE_REPLICA}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Documented
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface TargetDataSource {

  /**
   * Target datasource key (e.g. PRIMARY or REPLICA).
   *
   * @return datasource identifier key
   */
  String value() default DataSourceConstant.DATASOURCE_PRIMARY;
}

