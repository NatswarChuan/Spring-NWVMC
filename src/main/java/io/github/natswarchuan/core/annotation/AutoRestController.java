package io.github.natswarchuan.core.annotation;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation marked on controller interfaces to trigger automated Dynamic Proxy creation
 * and RESTful endpoint mapping based on controller naming and entity structure.
 *
 * <p>Supports granular endpoint enabling/disabling via {@link #enabledEndpoints()} and
 * {@link #disabledEndpoints()} (e.g. disable "delete", "batchDelete" or "streamEvents").
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface AutoRestController {

  /**
   * Optional custom base path. If empty, the framework derives it from the controller name
   * in kebab-case plural form (e.g., {@code /api/v1/products}).
   *
   * @return custom path
   */
  String path() default CommonConstant.EMPTY_STRING;

  /**
   * Alias for {@link #path()}.
   *
   * @return custom path
   */
  String basePath() default CommonConstant.EMPTY_STRING;

  /**
   * Optional target entity name. If empty, the framework extracts it from controller interface name.
   *
   * @return custom entity name
   */
  String entityName() default CommonConstant.EMPTY_STRING;

  /**
   * List of specific method names or categories to enable. If empty, all 40 contracts (38 visible
   * in Swagger UI by default) are enabled unless disabled.
   *
   * @return array of enabled endpoint names or categories
   */
  String[] enabledEndpoints() default {};

  /**
   * List of specific method names or categories to disable (e.g. {"delete", "batchDelete", "exportCsv"}).
   *
   * @return array of disabled endpoint names or categories
   */
  String[] disabledEndpoints() default {};

  /**
   * Explicit flag to activate nested sub-resource navigation endpoint (/{id}/**).
   * Defaults to false to prevent route bloat in enterprise schemas with 100+ tables.
   *
   * @return true if nested sub-resources should be enabled for this controller
   */
  boolean enableNestedSubResources() default false;

  /**
   * Optional DTO type used to decouple serialized read responses from JPA entity internals.
   *
   * @return optional read DTO class, defaulting to {@link Void}
   */
  Class<?> readDto() default Void.class;

  /**
   * Optional DTO type validating incoming creation request payloads cleanly.
   *
   * @return optional create DTO class, defaulting to {@link Void}
   */
  Class<?> createDto() default Void.class;

  /**
   * Optional DTO type validating incoming update request payloads cleanly.
   *
   * @return optional update DTO class, defaulting to {@link Void}
   */
  Class<?> updateDto() default Void.class;
}
