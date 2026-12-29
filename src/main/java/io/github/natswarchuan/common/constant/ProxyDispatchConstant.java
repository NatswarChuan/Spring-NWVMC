package io.github.natswarchuan.common.constant;

import java.util.Set;

/**
 * High-performance O(1) lookup constants for controller proxy method classification and dispatch.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class ProxyDispatchConstant {

  private ProxyDispatchConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Immutable O(1) set of read-only dynamic controller method names. */
  public static final Set<String> READ_CONTROLLER_METHODS =
      Set.of(
          CommonConstant.METHOD_GET_PAGE,
          CommonConstant.METHOD_GET_KEYSET_PAGE,
          CommonConstant.METHOD_GET_ALL,
          CommonConstant.METHOD_COUNT,
          CommonConstant.METHOD_EXISTS,
          CommonConstant.METHOD_AGGREGATE,
          CommonConstant.METHOD_GET_DISTINCT,
          CommonConstant.METHOD_GET_TOP,
          CommonConstant.METHOD_GROUP_BY_ANALYTICS,
          CommonConstant.METHOD_EXPORT_CSV,
          CommonConstant.METHOD_EXPORT_JSONL,
          CommonConstant.METHOD_GET_METADATA,
          CommonConstant.METHOD_GET_SCHEMA_TYPESCRIPT,
          CommonConstant.METHOD_GET_SCHEMA_JSON,
          CommonConstant.METHOD_GET_SCHEMA_ZOD,
          CommonConstant.METHOD_GET_SCHEMA_CLIENT,
          CommonConstant.METHOD_GET_SCHEMA_TANSTACK,
          CommonConstant.METHOD_GET_ENTITY_HEALTH,
          CommonConstant.METHOD_COMPARE_ENTITY_DIFF,
          CommonConstant.METHOD_NAVIGATE_SUB_RESOURCES,
          CommonConstant.METHOD_GET_BY_ID);

  /** Immutable O(1) set of entity schema and client generation method names. */
  public static final Set<String> SCHEMA_METHODS =
      Set.of(
          CommonConstant.METHOD_GET_SCHEMA_TYPESCRIPT,
          CommonConstant.METHOD_GET_SCHEMA_JSON,
          CommonConstant.METHOD_GET_SCHEMA_ZOD,
          CommonConstant.METHOD_GET_SCHEMA_CLIENT,
          CommonConstant.METHOD_GET_SCHEMA_TANSTACK);

  /** Immutable O(1) set of {@link Object} standard method names handled natively by proxy. */
  public static final Set<String> OBJECT_STANDARD_METHODS =
      Set.of(
          CommonConstant.METHOD_TO_STRING,
          CommonConstant.METHOD_HASH_CODE,
          CommonConstant.METHOD_EQUALS);
}

