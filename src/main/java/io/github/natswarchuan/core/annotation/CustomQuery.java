package io.github.natswarchuan.core.annotation;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative annotation enabling custom, complex SQL execution (Native SQL, JPQL, or Dynamic SQL)
 * on dynamic proxy controller interface methods, delivering MyBatis-like SQL customizability
 * with zero controller/service boilerplate.
 *
 * <p>Supports parameterized queries with named parameters (:paramName), native vendor-specific
 * SQL (CTE, Window functions, aggregations, joins), automatic DTO projection mapping, and
 * dynamic SQL evaluation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface CustomQuery {

  /**
   * The SQL or JPQL query string to execute.
   * Named parameters can be referenced using {@code :paramName} or positional {@code ?1}.
   *
   * @return query string
   */
  String value() default CommonConstant.EMPTY_STRING;

  /**
   * Whether the provided query is raw native SQL (e.g. PostgreSQL, MySQL, H2) or JPQL.
   * Defaults to {@code true} for maximal enterprise SQL expressiveness (like MyBatis).
   *
   * @return {@code true} if native SQL, {@code false} if JPQL
   */
  boolean nativeQuery() default true;

  /**
   * Target result mapping class for projections.
   * If set to {@code Void.class}, the return type of the method is used.
   * Supports standard DTO classes, Map representations, or Entity classes.
   *
   * @return target result class
   */
  Class<?> resultClass() default Void.class;

  /**
   * Optional custom SQL provider bean name or class implementing dynamic query generation.
   * Allows MyBatis-style dynamic SQL with complex conditions, trims, and branching in Java.
   *
   * @return SQL provider class
   */
  Class<?> sqlProvider() default Void.class;

  /**
   * Method name on the {@link #sqlProvider()} class that generates the dynamic SQL query.
   *
   * @return provider method name
   */
  String providerMethod() default CommonConstant.EMPTY_STRING;

  /**
   * Whether this custom query performs a mutative write operation (INSERT, UPDATE, DELETE).
   * Defaults to {@code false} (read-only SELECT).
   *
   * @return {@code true} if write operation
   */
  boolean modifying() default false;
}

