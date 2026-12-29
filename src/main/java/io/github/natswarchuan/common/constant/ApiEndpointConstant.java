package io.github.natswarchuan.common.constant;

import java.util.Set;

/**
 * Constants defining URI paths, query parameters and default values for the RESTful API.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class ApiEndpointConstant {

  private ApiEndpointConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Base prefix for all version 1 APIs. */
  public static final String API_V1_BASE = "/api/v1";

  /** Path variable for the entity identifier. */
  public static final String PATH_ID = "/{id}";

  /** Sub-path for Keyset pagination queries (Cursor-based O(1)). */
  public static final String PATH_KEYSET = "/keyset";

  /** Sub-path for querying the full list without pagination. */
  public static final String PATH_ALL = "/all";

  /** Sub-path for counting records matching the filter. */
  public static final String PATH_COUNT = "/count";

  /** Sub-path for checking the existence of records matching the filter. */
  public static final String PATH_EXISTS = "/exists";

  /** Sub-path for aggregate statistics (COUNT, SUM, AVG, MIN, MAX) on a numeric field. */
  public static final String PATH_AGGREGATE = "/aggregate";

  /** Sub-path for retrieving distinct values to populate UI filters. */
  public static final String PATH_DISTINCT = "/distinct";

  /** Sub-path for Top-N ranking queries by a numeric field. */
  public static final String PATH_TOP = "/top";

  /** Sub-path for restoring a soft-deleted record (Soft Delete Restore). */
  public static final String PATH_RESTORE = "/{id}/restore";

  /** Sub-path for State Machine workflow state transitions. */
  public static final String PATH_TRANSITION = "/{id}/transition";

  /** Sub-path for atomic increment/decrement of a numeric field (stock, budget, views, points). */
  public static final String PATH_INCREMENT = "/{id}/increment";

  /** Sub-path for declarative RFC 6902 JSON Patch operations. */
  public static final String PATH_PATCH_RFC6902 = "/{id}/patch-rfc6902";

  /** Sub-path for declarative entity state comparison (Diff Engine). */
  public static final String PATH_DIFF = "/{id}/diff";

  /** Parameter name for the target entity identifier in diff comparison queries. */
  public static final String PARAM_TARGET_ID = "targetId";

  /** Standard RFC 6902 JSON Patch media type. */
  public static final String MEDIA_TYPE_APPLICATION_JSON_PATCH_VALUE = "application/json-patch+json";

  /** Sub-path for bulk updating records by dynamic filter criteria. */
  public static final String PATH_BATCH_UPDATE = "/batch-update";

  /** Sub-path for cloning an existing record. */
  public static final String PATH_CLONE = "/{id}/clone";

  /** Sub-path for the Upsert operation (create or update by unique key). */
  public static final String PATH_UPSERT = "/upsert";

  /** Sub-path for the Batch Upsert operation. */
  public static final String PATH_UPSERT_BATCH = "/upsert-batch";

  /** Sub-path for multi-dimensional grouping statistics (GROUP BY BI Analytics). */
  public static final String PATH_GROUP_BY = "/group-by";

  /** Sub-path for exporting CSV reports by dynamic filter criteria. */
  public static final String PATH_EXPORT_CSV = "/export/csv";

  /** Sub-path for exporting JSON Lines (JSONL / NDJSON) streaming reports by dynamic filter criteria. */
  public static final String PATH_EXPORT_JSONL = "/export/jsonl";

  /** Sub-path for bulk importing records from CSV content. */
  public static final String PATH_IMPORT_CSV = "/import/csv";

  /** Sub-path for bulk importing records from JSON Lines (JSONL / NDJSON) content. */
  public static final String PATH_IMPORT_JSONL = "/import/jsonl";

  /** Standard UTF-8 JSON Lines (NDJSON) media type. */
  public static final String MEDIA_TYPE_APPLICATION_NDJSON_VALUE = "application/x-ndjson";

  /** Standard JSONL media type. */
  public static final String MEDIA_TYPE_APPLICATION_JSONL_VALUE = "application/jsonl";

  /** Sub-path for batch operations (Batch Create / Batch Delete). */
  public static final String PATH_BATCH = "/batch";

  /** Sub-path for chunked batch processing flushing/clearing per chunk (response list scales with submitted items). */
  public static final String PATH_BATCH_CHUNKED = "/batch-chunked";

  /** Sub-path for querying entity structure and relationship metadata. */
  public static final String PATH_METADATA = "/metadata";

  /** Sub-path for the real-time Server-Sent Events stream. */
  public static final String PATH_STREAM = "/stream";

  /** Path for checking existence by tax code. */
  public static final String PATH_EXISTS_BY_TAX_CODE = "/exists-by-tax-code/{taxCode}";

  /** Path for searching or counting by order status. */
  public static final String PATH_BY_STATUS = "/by-status/{orderStatus}";

  /** Path for searching employees by minimum salary and department code. */
  public static final String PATH_SEARCH_BY_SALARY_AND_DEPT = "/search-by-salary-and-dept";

  /** Business path for promoting an employee. */
  public static final String PATH_PROMOTE = "/{id}/promote";

  /** Path for searching by static slug. */
  public static final String PATH_BY_SLUG = "/by-slug/{slug}";

  /** Sub-path for exporting TypeScript interface definitions. */
  public static final String PATH_SCHEMA_TYPESCRIPT = "/schema/typescript";

  /** Sub-path for exporting Draft-07 JSON Schema. */
  public static final String PATH_SCHEMA_JSON = "/schema/json";

  /** Sub-path for exporting TypeScript Zod validation schema. */
  public static final String PATH_SCHEMA_ZOD = "/schema/zod";

  /** Sub-path for exporting typed zero-dependency TypeScript Fetch client. */
  public static final String PATH_SCHEMA_CLIENT = "/schema/client";

  /** Sub-path for exporting typed TanStack React Query v5 hooks. */
  public static final String PATH_SCHEMA_TANSTACK = "/schema/tanstack";

  /** Sub-path for entity controller proxy live health inspection. */
  public static final String PATH_ENTITY_HEALTH = "/health";

  /** Sub-path for navigating arbitrary depth nested sub-resources. */
  public static final String PATH_SUB_RESOURCES_WILDCARD = "/{id}/**";

  /** Alias sub-path for restoring a soft-deleted record. */
  public static final String PATH_RESTORE_ID = PATH_RESTORE;

  /** Alias sub-path for transitioning state. */
  public static final String PATH_TRANSITION_STATE = PATH_TRANSITION;

  /** Alias sub-path for cloning an entity record. */
  public static final String PATH_CLONE_ID = PATH_CLONE;

  /** Alias sub-path for TypeScript schema generation. */
  public static final String PATH_TYPESCRIPT_SCHEMA = PATH_SCHEMA_TYPESCRIPT;

  /** Alias sub-path for JSON Schema generation. */
  public static final String PATH_JSON_SCHEMA = PATH_SCHEMA_JSON;

  /** Sub-path for executing group-by analytics. */
  public static final String PATH_GROUP_BY_ANALYTICS = "/group-by";

  /** Sub-path for real-time Server-Sent Events stream. */
  public static final String PATH_EVENTS_STREAM = "/events";

  /** Sub-path for retrieving entity schema context for AI agents. */
  public static final String PATH_AI_CONTEXT = "/ai/context";

  /** Sub-path for executing natural language queries through AI. */
  public static final String PATH_AI_QUERY = "/ai/query";

  /** Sub-path for retrieving natural language human policy rules. */
  public static final String PATH_HUMAN_POLICY = "/human-policy";

  /** Standard UTF-8 plain text response content type. */
  public static final String MEDIA_TYPE_TEXT_PLAIN_UTF8 = "text/plain;charset=UTF-8";

  /** Standard UTF-8 CSV response content type. */
  public static final String MEDIA_TYPE_TEXT_CSV_UTF8 = "text/csv;charset=UTF-8";

  /** Default page number string value for @RequestParam. */
  public static final String DEFAULT_PAGE_STR = "0";

  /** Default page size string value for @RequestParam. */
  public static final String DEFAULT_SIZE_STR = "20";

  /** Sentinel page size string indicating omitted size delegates to configured default-page-size. */
  public static final String UNSPECIFIED_SIZE_STR = "-1";

  /** Default Top-N limit string value for @RequestParam. */
  public static final String DEFAULT_TOP_LIMIT_STR = "5";

  /** Name of the id path variable. */
  public static final String PARAM_ID = "id";

  /** Query parameter name for aggregation function (COUNT, SUM, AVG, MIN, MAX). */
  public static final String PARAM_FUNCTION = "function";

  /** Query parameter name for group-by field in analytics queries. */
  public static final String PARAM_GROUP_BY = "groupBy";

  /** Query parameter name for the field to aggregate. */
  public static final String PARAM_FIELD = "field";

  /** Query parameter name for the Top-N limit. */
  public static final String PARAM_LIMIT = "limit";

  /** Query parameter name for the target state in the State Machine. */
  public static final String PARAM_TARGET_STATE = "targetState";

  /** Query parameter name for the numeric change amount (delta). */
  public static final String PARAM_DELTA = "delta";

  /** Query parameter name for the grouping field in Group-By Analytics. */
  public static final String PARAM_GROUP_FIELD = "groupField";

  /** Query parameter name for the numeric value field in Group-By Analytics. */
  public static final String PARAM_VALUE_FIELD = "valueField";

  /** Query parameter name for the page number. */
  public static final String PARAM_PAGE = "page";

  /** Query parameter name for the page size. */
  public static final String PARAM_SIZE = "size";

  /** Query parameter name for the sort field. */
  public static final String PARAM_SORT = "sort";

  /** Query parameter name for the sort direction. */
  public static final String PARAM_DIR = "dir";

  /** Query parameter name for the full-text search keyword. */
  public static final String PARAM_SEARCH = "search";

  /** Query parameter name for the list of fields to search. */
  public static final String PARAM_SEARCH_FIELDS = "searchFields";

  /** Query parameter name for the UUIDv7 cursor used by Keyset Pagination. */
  public static final String PARAM_AFTER_ID = "afterId";

  /** Query parameter name for the list of relationships to eager-load. */
  public static final String PARAM_INCLUDE = "include";

  /** Name of the tax code path variable. */
  public static final String PARAM_TAX_CODE = "taxCode";

  /** Name of the order status path variable. */
  public static final String PARAM_ORDER_STATUS = "orderStatus";

  /** Parameter name for the minimum salary. */
  public static final String PARAM_MIN_SALARY = "minSalary";

  /** Parameter name for the department code. */
  public static final String PARAM_DEPT_CODE = "deptCode";

  /** Parameter name for the promotion bonus. */
  public static final String PARAM_BONUS = "bonus";

  /** Name of the slug path variable. */
  public static final String PARAM_SLUG = "slug";

  /** Query parameter for sparse fieldsets projection. */
  public static final String PARAM_FIELDS = "fields";

  /** Query parameter for selective association expansion via {@code ?expand=rel1,rel2}. */
  public static final String PARAM_EXPAND = "expand";

  /** Query parameter name for chunk size in chunked batch processing. */
  public static final String PARAM_CHUNK_SIZE = "chunkSize";

  /** Default chunk size string value for @RequestParam. */
  public static final String DEFAULT_CHUNK_SIZE_STR = "100";

  /** Attribute key for path within handler mapping in HandlerMapping. */
  public static final String ATTR_PATH_WITHIN_HANDLER_MAPPING =
      BridgeConstant.ATTR_PATH_WITHIN_HANDLER_MAPPING;

  /** Pre-allocated immutable set of reserved dynamic query pagination/projection parameter keys. */
  public static final Set<String> RESERVED_QUERY_PARAM_KEYS =
      Set.of(
          PARAM_PAGE,
          PARAM_SIZE,
          PARAM_SORT,
          PARAM_DIR,
          PARAM_SEARCH,
          PARAM_SEARCH_FIELDS,
          PARAM_AFTER_ID,
          PARAM_FIELD,
          PARAM_LIMIT,
          PARAM_GROUP_FIELD,
          PARAM_VALUE_FIELD,
          PARAM_FIELDS,
          PARAM_EXPAND);
}
