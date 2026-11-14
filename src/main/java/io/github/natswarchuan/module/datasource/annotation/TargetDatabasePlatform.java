package io.github.natswarchuan.module.datasource.annotation;

import io.github.natswarchuan.module.datasource.constant.DatabasePlatformConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declarative annotation routing entities, repositories, or services to a specific database platform and cluster.
 *
 * <p>Supports multi-database architectures including Primary/Replica sharding, isolated financial
 * database clusters, high-throughput analytics clusters, and multi-tenant database pools.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Documented
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface TargetDatabasePlatform {

  /**
   * The database platform engine (e.g. {@code POSTGRESQL}, {@code MYSQL}, {@code ORACLE}, {@code H2}).
   *
   * @return database platform identifier
   */
  String platform() default DatabasePlatformConstant.PLATFORM_H2;

  /**
   * Target database cluster or shard name (e.g. {@code PRIMARY}, {@code REPLICA}, {@code FINANCE_CLUSTER}).
   *
   * @return database cluster name
   */
  String cluster() default DatabasePlatformConstant.CLUSTER_PRIMARY;

  /**
   * Whether this routing preference specifies read-only transactions on read-replicas.
   *
   * @return true if read-only replica preferred
   */
  boolean readOnly() default false;
}

