package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardMediaType;
import io.github.natswarchuan.common.dto.AggregateResponseDto;
import io.github.natswarchuan.common.dto.AiQueryExecutionResultDto;
import io.github.natswarchuan.common.dto.AiQueryRequestDto;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.dto.EntityDiffReportDto;
import io.github.natswarchuan.common.dto.EntityHealthStatusDto;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.GroupByAnalyticsDto;
import io.github.natswarchuan.common.dto.HumanPolicySummaryDto;
import io.github.natswarchuan.common.dto.JsonPatchOperationDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.annotation.AutoDelete;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoPatch;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoPut;
import io.github.natswarchuan.core.annotation.AutoVariable;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalResultDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Pure Java master contract providing automatic 25 RESTful endpoints for any entity.
 *
 * <p>Implemented dynamically at runtime by {@code ControllerProxyInvocationHandler} with zero compile-time Spring imports.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
public interface AutoApiController<E> {

  /**
   * Paged query with filtering, sorting, and field-level security.
   *
   * @param page page index starting from 0
   * @param size page size
   * @param queryParams dynamic query parameters
   * @return paginated response payload
   */
  @AutoGet
  ApiResponse<PageResponse<E>> getPage(
      @AutoParam(
          name = ApiEndpointConstant.PARAM_PAGE,
          defaultValue = ApiEndpointConstant.DEFAULT_PAGE_STR
      ) int page,
      @AutoParam(
          name = ApiEndpointConstant.PARAM_SIZE,
          defaultValue = ApiEndpointConstant.DEFAULT_SIZE_STR
      ) int size,
      @AutoParam Map<String, String> queryParams);

  /**
   * O(1) keyset pagination based on UUIDv7 for Big Data streaming.
   *
   * @param afterId cursor ID from previous page
   * @param size page size
   * @param queryParams query parameters
   * @return paginated response with cursor
   */
  @AutoGet(ApiEndpointConstant.PATH_KEYSET)
  ApiResponse<PageResponse<E>> getKeysetPage(
      @AutoParam(
          name = ApiEndpointConstant.PARAM_AFTER_ID,
          required = false
      ) String afterId,
      @AutoParam(
          name = ApiEndpointConstant.PARAM_SIZE,
          defaultValue = ApiEndpointConstant.DEFAULT_SIZE_STR
      ) int size,
      @AutoParam Map<String, String> queryParams);

  /**
   * Retrieves all matching entity records without offset pagination.
   *
   * @param queryParams query filter criteria
   * @return list of matching entities
   */
  @AutoGet(ApiEndpointConstant.PATH_ALL)
  ApiResponse<List<E>> getAll(@AutoParam Map<String, String> queryParams);

  /**
   * Counts total matching records.
   *
   * @param queryParams query filter criteria
   * @return total matching record count
   */
  @AutoGet(ApiEndpointConstant.PATH_COUNT)
  ApiResponse<Long> count(@AutoParam Map<String, String> queryParams);

  /**
   * Checks existence of at least one matching record.
   *
   * @param queryParams query filter criteria
   * @return true if record exists
   */
  @AutoGet(ApiEndpointConstant.PATH_EXISTS)
  ApiResponse<Boolean> exists(@AutoParam Map<String, String> queryParams);

  /**
   * Executes statistical aggregation (SUM, AVG, MIN, MAX, COUNT).
   *
   * @param field property name to aggregate
   * @param queryParams filter parameters
   * @return aggregation result
   */
  @AutoGet(ApiEndpointConstant.PATH_AGGREGATE)
  ApiResponse<AggregateResponseDto> aggregate(
      @AutoParam(name = ApiEndpointConstant.PARAM_FIELD) String field,
      @AutoParam Map<String, String> queryParams);

  /**
   * Finds distinct values of a target field.
   *
   * @param field property name
   * @param queryParams filter criteria
   * @return list of distinct string values
   */
  @AutoGet(ApiEndpointConstant.PATH_DISTINCT)
  ApiResponse<List<String>> findDistinctValues(
      @AutoParam(name = ApiEndpointConstant.PARAM_FIELD) String field,
      @AutoParam Map<String, String> queryParams);

  /**
   * Finds top N records ordered by a target property.
   *
   * @param field sorting property
   * @param limit maximum record count
   * @param queryParams filter criteria
   * @return top records
   */
  @AutoGet(ApiEndpointConstant.PATH_TOP)
  ApiResponse<List<E>> findTopRecords(
      @AutoParam(name = ApiEndpointConstant.PARAM_FIELD) String field,
      @AutoParam(
          name = ApiEndpointConstant.PARAM_LIMIT,
          defaultValue = ApiEndpointConstant.DEFAULT_TOP_LIMIT_STR
      ) int limit,
      @AutoParam Map<String, String> queryParams);

  /**
   * Executes GROUP BY analytics.
   *
   * @param groupByField group-by attribute
   * @param aggregateField field to aggregate
   * @param function aggregation function
   * @param queryParams filter criteria
   * @return list of grouped analytics
   */
  @AutoGet(ApiEndpointConstant.PATH_GROUP_BY_ANALYTICS)
  ApiResponse<List<GroupByAnalyticsDto>> groupByAnalytics(
      @AutoParam Map<String, String> queryParams);

  /**
   * Exports matching records as RFC-4180 CSV format.
   *
   * @param queryParams filter criteria
   * @return CSV string
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_EXPORT_CSV,
      produces = ApiEndpointConstant.MEDIA_TYPE_TEXT_CSV_UTF8
  )
  String exportCsv(@AutoParam Map<String, String> queryParams);

  /**
   * Exports matching records as streaming JSON Lines (NDJSON).
   *
   * @param queryParams filter criteria
   * @return NDJSON newline-delimited stream
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_EXPORT_JSONL,
      produces = ApiEndpointConstant.MEDIA_TYPE_APPLICATION_NDJSON_VALUE
  )
  String exportJsonl(@AutoParam Map<String, String> queryParams);

  /**
   * Retrieves schema metadata descriptor.
   *
   * @return entity metadata DTO
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_METADATA,
      produces = StandardMediaType.APPLICATION_JSON_VALUE
  )
  ApiResponse<EntityMetadataDto> getMetadata();

  /**
   * Generates TypeScript interface definitions.
   *
   * @return TypeScript type definition string
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_TYPESCRIPT_SCHEMA,
      produces = StandardMediaType.TEXT_PLAIN_VALUE
  )
  String generateTypeScript();

  /**
   * Generates JSON Schema draft-07.
   *
   * @return JSON Schema map
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_JSON_SCHEMA,
      produces = StandardMediaType.APPLICATION_JSON_VALUE
  )
  ApiResponse<Map<String, Object>> getJsonSchema();

  /**
   * Retrieves a single entity record by its UUIDv7 primary key.
   *
   * @param id UUIDv7 identifier
   * @return entity record
   */
  @AutoGet(ApiEndpointConstant.PATH_ID)
  ApiResponse<E> getById(@AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id);

  /**
   * Creates a new entity with auditing, UUIDv7 generation, and lifecycle callbacks.
   *
   * @param entity entity payload
   * @return created entity
   */
  @AutoPost
  ApiResponse<E> create(@Valid @AutoBody E entity);

  /**
   * Batch creates multiple entity records in chunked batches.
   *
   * @param entities list of entities
   * @return list of persisted entities
   */
  @AutoPost(ApiEndpointConstant.PATH_BATCH)
  ApiResponse<List<E>> createBatch(@Valid @AutoBody List<E> entities);

  /**
   * Upserts a single entity record by unique key or primary key.
   *
   * @param entity entity payload
   * @return created or updated entity
   */
  @AutoPost(ApiEndpointConstant.PATH_UPSERT)
  ApiResponse<E> upsert(@Valid @AutoBody E entity);

  /**
   * Batch upserts multiple entity records.
   *
   * @param entities list of entities
   * @return list of upserted entities
   */
  @AutoPost(ApiEndpointConstant.PATH_UPSERT_BATCH)
  ApiResponse<List<E>> upsertBatch(@Valid @AutoBody List<E> entities);

  /**
   * High-performance chunked batch processing with O(1) memory and diagnostic errors.
   *
   * @param items list of entities to process
   * @param chunkSize batch chunk size
   * @return batch execution result
   */
  @AutoPost(ApiEndpointConstant.PATH_BATCH_CHUNKED)
  ApiResponse<BatchExecutionResultDto> batchChunked(
      @AutoBody List<E> items,
      @AutoParam(
          name = ApiEndpointConstant.PARAM_CHUNK_SIZE,
          defaultValue = ApiEndpointConstant.DEFAULT_CHUNK_SIZE_STR
      ) int chunkSize);

  /**
   * Atomically adjusts a numeric field (increment/decrement).
   *
   * @param id UUIDv7 identifier
   * @param queryParams adjustment parameters (field, delta)
   * @return updated entity
   */
  @AutoPatch(ApiEndpointConstant.PATH_INCREMENT)
  ApiResponse<E> adjustNumericField(
      @AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id,
      @AutoParam Map<String, String> queryParams);

  /**
   * Updates multiple records matching dynamic query filter criteria.
   *
   * @param queryParams dynamic query filter criteria
   * @param patchPayload partial patch entity payload
   * @return list of updated entities
   */
  @AutoPatch(ApiEndpointConstant.PATH_BATCH_UPDATE)
  ApiResponse<List<E>> updateBatchByFilter(
      @AutoParam Map<String, String> queryParams,
      @AutoBody E patchPayload);

  /**
   * Updates an existing entity record by primary key.
   *
   * @param id UUIDv7 identifier
   * @param entity updated entity payload
   * @return updated entity
   */
  @AutoPut(ApiEndpointConstant.PATH_ID)
  ApiResponse<E> update(
      @AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id,
      @Valid @AutoBody E entity);

  /**
   * Partially updates an existing entity record by primary key.
   *
   * @param id UUIDv7 identifier
   * @param entity updated entity payload
   * @return updated entity
   */
  @AutoPatch(ApiEndpointConstant.PATH_ID)
  ApiResponse<E> patch(
      @AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id,
      @AutoBody E entity);

  /**
   * Soft-deletes or permanently removes an entity record by primary key.
   *
   * @param id UUIDv7 identifier
   * @return empty response
   */
  @AutoDelete(ApiEndpointConstant.PATH_ID)
  ApiResponse<Void> deleteById(@AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id);

  /**
   * Restores a soft-deleted entity record.
   *
   * @param id UUIDv7 identifier
   * @return restored entity
   */
  @AutoPost(ApiEndpointConstant.PATH_RESTORE_ID)
  ApiResponse<E> restoreById(@AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id);

  /**
   * Transitions entity state machine.
   *
   * @param id UUIDv7 identifier
   * @param targetState destination state name
   * @return entity after transition
   */
  @AutoPost(ApiEndpointConstant.PATH_TRANSITION_STATE)
  ApiResponse<E> transitionState(
      @AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id,
      @AutoParam(name = ApiEndpointConstant.PARAM_TARGET_STATE) String targetState);

  /**
   * Clones an existing entity instance creating a detached duplicate.
   *
   * @param id UUIDv7 identifier of template entity
   * @return cloned entity
   */
  @AutoPost(ApiEndpointConstant.PATH_CLONE_ID)
  ApiResponse<E> cloneEntity(@AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id);

  /**
   * Streams real-time entity mutation events via SSE.
   *
   * @return streaming event emitter object
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_EVENTS_STREAM,
      produces = StandardMediaType.TEXT_EVENT_STREAM_VALUE
  )
  Object streamEvents();

  /**
   * Generates AI context prompt describing entity structure.
   *
   * @return AI system context string
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_AI_CONTEXT,
      produces = StandardMediaType.APPLICATION_JSON_VALUE
  )
  ApiResponse<String> getAiContext();

  /**
   * Executes AI natural language query against entity data.
   *
   * @param requestDto query request DTO
   * @return query execution result
   */
  @AutoPost(
      value = ApiEndpointConstant.PATH_AI_QUERY,
      consumes = StandardMediaType.APPLICATION_JSON_VALUE,
      produces = StandardMediaType.APPLICATION_JSON_VALUE
  )
  ApiResponse<AiQueryExecutionResultDto> queryAi(
      @Valid @AutoBody AiQueryRequestDto requestDto);

  /**
   * Retrieves human-language business policy summaries.
   *
   * @return human policy summary DTO
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_HUMAN_POLICY,
      produces = StandardMediaType.APPLICATION_JSON_VALUE
  )
  ApiResponse<HumanPolicySummaryDto> getPolicySummary();

  /**
   * Retrieves operational health telemetry.
   *
   * @return entity health status DTO
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_ENTITY_HEALTH,
      produces = StandardMediaType.APPLICATION_JSON_VALUE
  )
  ApiResponse<EntityHealthStatusDto> getEntityHealth();

  /**
   * Imports multiple records from standard RFC-4180 CSV content.
   *
   * @param csvContent raw CSV string
   * @return batch execution result
   */
  @AutoPost(
      value = ApiEndpointConstant.PATH_IMPORT_CSV,
      consumes = {
          ApiEndpointConstant.MEDIA_TYPE_TEXT_CSV_UTF8,
          StandardMediaType.TEXT_PLAIN_VALUE,
          StandardMediaType.APPLICATION_JSON_VALUE
      },
      produces = StandardMediaType.APPLICATION_JSON_VALUE
  )
  ApiResponse<BatchExecutionResultDto> importCsv(
      @AutoBody String csvContent);

  /**
   * Imports multiple records from streaming JSON Lines (NDJSON).
   *
   * @param jsonlContent raw JSONL string
   * @return batch execution result
   */
  @AutoPost(
      value = ApiEndpointConstant.PATH_IMPORT_JSONL,
      consumes = {
          ApiEndpointConstant.MEDIA_TYPE_APPLICATION_NDJSON_VALUE,
          ApiEndpointConstant.MEDIA_TYPE_APPLICATION_JSONL_VALUE,
          StandardMediaType.TEXT_PLAIN_VALUE,
          StandardMediaType.APPLICATION_JSON_VALUE
      },
      produces = StandardMediaType.APPLICATION_JSON_VALUE
  )
  ApiResponse<BatchExecutionResultDto> importJsonl(
      @AutoBody String jsonlContent);

  /**
   * Applies RFC 6902 JSON Patch operations to target entity.
   *
   * @param id UUIDv7 identifier of entity to patch
   * @param operations list of RFC 6902 patch operations
   * @return updated entity
   */
  @AutoPatch(
      value = ApiEndpointConstant.PATH_PATCH_RFC6902,
      consumes = {
          ApiEndpointConstant.MEDIA_TYPE_APPLICATION_JSON_PATCH_VALUE,
          StandardMediaType.APPLICATION_JSON_VALUE
      },
      produces = StandardMediaType.APPLICATION_JSON_VALUE
  )
  ApiResponse<E> patchRfc6902(
      @AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id,
      @AutoBody List<JsonPatchOperationDto> operations);

  /**
   * Compares state differences between two entities.
   *
   * @param id source entity identifier
   * @param targetId target entity identifier
   * @return diff report DTO
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_DIFF,
      produces = StandardMediaType.APPLICATION_JSON_VALUE
  )
  ApiResponse<EntityDiffReportDto> compareEntityDiff(
      @AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id,
      @AutoParam(name = ApiEndpointConstant.PARAM_TARGET_ID) UUID targetId);

  /**
   * Navigates arbitrary-depth nested sub-resources.
   *
   * @param id root parent entity identifier
   * @param request HTTP request
   * @param queryParams filtering parameters
   * @return sub-resource traversal result
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_SUB_RESOURCES_WILDCARD,
      produces = StandardMediaType.APPLICATION_JSON_VALUE
  )
  ApiResponse<SubResourceTraversalResultDto> navigateSubResources(
      @AutoVariable(ApiEndpointConstant.PARAM_ID) UUID id,
      HttpServletRequest request,
      @AutoParam Map<String, String> queryParams);

  /**
   * Default method returning controller operational status.
   *
   * @return ACTIVE status string
   */
  default String getControllerStatus() {
    return CommonConstant.STATUS_ACTIVE;
  }
}
