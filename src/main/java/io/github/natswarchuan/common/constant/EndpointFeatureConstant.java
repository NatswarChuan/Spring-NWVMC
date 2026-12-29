package io.github.natswarchuan.common.constant;

/**
 * Constants defining canonical method identifiers, legacy aliases, and functional group tags for
 * selectively enabling or disabling auto-generated REST endpoints on {@link
 * io.github.natswarchuan.core.annotation.AutoRestController}.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-07
 */
public final class EndpointFeatureConstant {

  private EndpointFeatureConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  // Canonical method names across AutoApiController capability interfaces:
  public static final String METHOD_GET_PAGE = "getPage";
  public static final String METHOD_GET_KEYSET = "getKeysetPage";
  public static final String METHOD_GET_ALL = "getAll";
  public static final String METHOD_COUNT = "count";
  public static final String METHOD_EXISTS = "exists";
  public static final String METHOD_DISTINCT = "findDistinctValues";
  public static final String METHOD_TOP = "findTopRecords";
  public static final String METHOD_AGGREGATE = "aggregate";
  public static final String METHOD_GET_BY_ID = "getById";
  public static final String METHOD_CREATE = "create";
  public static final String METHOD_UPSERT = "upsert";
  public static final String METHOD_BATCH_CREATE = "createBatch";
  public static final String METHOD_UPSERT_BATCH = "upsertBatch";
  public static final String METHOD_BATCH_CREATE_CHUNKED = "batchChunked";
  public static final String METHOD_UPDATE = "update";
  public static final String METHOD_PARTIAL_UPDATE = "patch";
  public static final String METHOD_PATCH_RFC6902 = "patchRfc6902";
  public static final String METHOD_INCREMENT = "adjustNumericField";
  public static final String METHOD_TRANSITION = "transitionState";
  public static final String METHOD_DELETE = "deleteById";
  public static final String METHOD_BATCH_DELETE = "batchDelete";
  public static final String METHOD_RESTORE = "restoreById";
  public static final String METHOD_BATCH_UPDATE = "updateBatchByFilter";
  public static final String METHOD_CLONE = "cloneEntity";
  public static final String METHOD_GROUP_BY = "groupByAnalytics";
  public static final String METHOD_EXPORT_CSV = "exportCsv";
  public static final String METHOD_EXPORT_JSONL = "exportJsonl";
  public static final String METHOD_IMPORT_CSV = "importCsv";
  public static final String METHOD_IMPORT_JSONL = "importJsonl";
  public static final String METHOD_COMPARE_ENTITY_DIFF = "compareEntityDiff";
  public static final String METHOD_GET_ENTITY_HEALTH = "getEntityHealth";
  public static final String METHOD_STREAM_EVENTS = "streamEvents";
  public static final String METHOD_GET_AI_CONTEXT = "getAiContext";
  public static final String METHOD_AI_QUERY = "queryAi";
  public static final String METHOD_GET_POLICY_SUMMARY = "getPolicySummary";
  public static final String METHOD_GET_METADATA = "getMetadata";
  public static final String METHOD_GET_SCHEMA_TYPESCRIPT = "generateTypeScript";
  public static final String METHOD_GET_SCHEMA_JSON = "getJsonSchema";
  public static final String METHOD_GET_SCHEMA_ZOD = "generateZodSchema";
  public static final String METHOD_GET_SCHEMA_CLIENT = "generateTypedApiClient";
  public static final String METHOD_GET_SCHEMA_TANSTACK = "generateTanStackQueryHooks";
  public static final String METHOD_NAVIGATE_SUB_RESOURCES = "navigateSubResources";

  // Backward-compatible lowercase alias keys accepted in enabledEndpoints / disabledEndpoints:
  public static final String ALIAS_GET_KEYSET = "getkeyset";
  public static final String ALIAS_DISTINCT = "distinct";
  public static final String ALIAS_TOP = "top";
  public static final String ALIAS_BATCH_CREATE = "batchcreate";
  public static final String ALIAS_BATCH_CREATE_CHUNKED = "batchcreatechunked";
  public static final String ALIAS_PARTIAL_UPDATE = "partialupdate";
  public static final String ALIAS_INCREMENT = "increment";
  public static final String ALIAS_TRANSITION = "transition";
  public static final String ALIAS_DELETE = "delete";
  public static final String ALIAS_RESTORE = "restore";
  public static final String ALIAS_BATCH_UPDATE = "batchupdate";
  public static final String ALIAS_CLONE = "clone";
  public static final String ALIAS_GROUP_BY = "groupby";
  public static final String ALIAS_AI_QUERY = "aiquery";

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
