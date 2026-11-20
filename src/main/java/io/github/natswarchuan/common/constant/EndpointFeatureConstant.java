package io.github.natswarchuan.common.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining feature flags and method identifiers for selectively enabling or disabling
 * auto-generated REST endpoints on {@link io.github.natswarchuan.core.annotation.AutoRestController}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class EndpointFeatureConstant {

  private EndpointFeatureConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  // Method names in AutoApiController:
  public static final String METHOD_GET_PAGE = "getPage";
  public static final String METHOD_GET_KEYSET = "getKeyset";
  public static final String METHOD_GET_ALL = "getAll";
  public static final String METHOD_COUNT = "count";
  public static final String METHOD_EXISTS = "exists";
  public static final String METHOD_DISTINCT = "distinct";
  public static final String METHOD_TOP = "top";
  public static final String METHOD_AGGREGATE = "aggregate";
  public static final String METHOD_GET_BY_ID = "getById";
  public static final String METHOD_CREATE = "create";
  public static final String METHOD_BATCH_CREATE = "batchCreate";
  public static final String METHOD_BATCH_CREATE_CHUNKED = "batchCreateChunked";
  public static final String METHOD_UPDATE = "update";
  public static final String METHOD_PARTIAL_UPDATE = "partialUpdate";
  public static final String METHOD_INCREMENT = "increment";
  public static final String METHOD_TRANSITION = "transition";
  public static final String METHOD_DELETE = "delete";
  public static final String METHOD_BATCH_DELETE = "batchDelete";
  public static final String METHOD_RESTORE = "restore";
  public static final String METHOD_BATCH_UPDATE = "batchUpdate";
  public static final String METHOD_CLONE = "clone";
  public static final String METHOD_GROUP_BY = "groupBy";
  public static final String METHOD_EXPORT_CSV = "exportCsv";
  public static final String METHOD_STREAM_EVENTS = "streamEvents";
  public static final String METHOD_GET_AI_CONTEXT = "getAiContext";
  public static final String METHOD_AI_QUERY = "aiQuery";
  public static final String METHOD_GET_POLICY_SUMMARY = "getPolicySummary";
  public static final String METHOD_GET_METADATA = "getMetadata";
  public static final String METHOD_GET_SCHEMA_TYPESCRIPT = "generateTypeScript";
  public static final String METHOD_GET_SCHEMA_JSON = "getJsonSchema";
  public static final String METHOD_GET_SCHEMA_ZOD = "generateZodSchema";
  public static final String METHOD_GET_SCHEMA_CLIENT = "generateTypedApiClient";
  public static final String METHOD_NAVIGATE_SUB_RESOURCES = "navigateSubResources";

  // Category tags:
  public static final String GROUP_READ = "READ";
  public static final String GROUP_WRITE = "WRITE";
  public static final String GROUP_DELETE = "DELETE";
  public static final String GROUP_BATCH = "BATCH";
  public static final String GROUP_ANALYTICS = "ANALYTICS";
  public static final String GROUP_AI = "AI";
  public static final String GROUP_STREAM = "STREAM";
  public static final String GROUP_SCHEMA = "SCHEMA";
  public static final String GROUP_SUB_RESOURCE = "SUB_RESOURCE";
}

