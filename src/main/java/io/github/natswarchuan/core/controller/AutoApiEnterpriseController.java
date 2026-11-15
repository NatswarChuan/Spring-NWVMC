package io.github.natswarchuan.core.controller;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardMediaTypeConstant;
import io.github.natswarchuan.common.dto.AiQueryExecutionResultDto;
import io.github.natswarchuan.common.dto.AiQueryRequestDto;
import io.github.natswarchuan.common.dto.BatchExecutionResultDto;
import io.github.natswarchuan.common.dto.EntityDiffReportDto;
import io.github.natswarchuan.common.dto.EntityHealthStatusDto;
import io.github.natswarchuan.common.dto.HumanPolicySummaryDto;
import io.github.natswarchuan.common.dto.JsonPatchOperationDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.annotation.AutoPatch;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoVariable;
import io.github.natswarchuan.subresource.dto.SubResourceTraversalResultDto;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Enterprise workflow, AI, real-time SSE, policy, diff, RFC-6902 patch, bulk import, and
 * sub-resource traversal contract inherited by {@link AutoApiController}.
 *
 * @param <E> JPA entity type
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public interface AutoApiEnterpriseController<E> {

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
   * <p>Hidden from Swagger UI because high-frequency SSE event streams cannot be invoked directly
   * from static OpenAPI documentation pages.
   *
   * @return streaming event emitter object
   */
  @Hidden
  @AutoGet(
      value = ApiEndpointConstant.PATH_EVENTS_STREAM,
      produces = StandardMediaTypeConstant.TEXT_EVENT_STREAM_VALUE)
  Object streamEvents();

  /**
   * Generates AI context prompt describing entity structure.
   *
   * @return AI system context string
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_AI_CONTEXT,
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
  ApiResponse<String> getAiContext();

  /**
   * Executes AI natural language query against entity data.
   *
   * @param requestDto query request DTO
   * @return query execution result
   */
  @AutoPost(
      value = ApiEndpointConstant.PATH_AI_QUERY,
      consumes = StandardMediaTypeConstant.APPLICATION_JSON_VALUE,
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
  ApiResponse<AiQueryExecutionResultDto> queryAi(@Valid @AutoBody AiQueryRequestDto requestDto);

  /**
   * Retrieves human-language business policy summaries.
   *
   * @return human policy summary DTO
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_HUMAN_POLICY,
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
  ApiResponse<HumanPolicySummaryDto> getPolicySummary();

  /**
   * Retrieves operational health telemetry.
   *
   * @return entity health status DTO
   */
  @AutoGet(
      value = ApiEndpointConstant.PATH_ENTITY_HEALTH,
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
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
        StandardMediaTypeConstant.TEXT_PLAIN_VALUE,
        StandardMediaTypeConstant.APPLICATION_JSON_VALUE
      },
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
  ApiResponse<BatchExecutionResultDto> importCsv(@AutoBody String csvContent);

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
        StandardMediaTypeConstant.TEXT_PLAIN_VALUE,
        StandardMediaTypeConstant.APPLICATION_JSON_VALUE
      },
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
  ApiResponse<BatchExecutionResultDto> importJsonl(@AutoBody String jsonlContent);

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
        StandardMediaTypeConstant.APPLICATION_JSON_VALUE
      },
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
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
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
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
      produces = StandardMediaTypeConstant.APPLICATION_JSON_VALUE)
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
