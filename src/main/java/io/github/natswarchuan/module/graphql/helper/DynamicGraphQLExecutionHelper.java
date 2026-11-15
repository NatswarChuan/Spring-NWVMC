package io.github.natswarchuan.module.graphql.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.core.helper.DynamicSchemaProjectionHelper;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.module.graphql.constant.GraphQLConstant;
import io.github.natswarchuan.module.graphql.dto.GraphQLRequestDto;
import io.github.natswarchuan.module.graphql.dto.GraphQLResponseDto;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper component executing GraphQL queries dynamically against framework entities and services.
 *
 * <p>Parses query strings, extracts requested field selections to eliminate over-fetching,
 * delegates data retrieval to {@link DynamicEntityCrudService}, and packages standard GraphQL responses.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicGraphQLExecutionHelper {

  private final EntityMetadataIntrospectorHelper introspectorHelper;
  private final DynamicEntityCrudService crudService;
  private final DynamicSchemaProjectionHelper projectionHelper;

  /**
   * Executes a GraphQL request payload and returns a standard GraphQL response.
   *
   * @param request GraphQL request containing query and variables
   * @return GraphQL response data and errors
   */
  public GraphQLResponseDto executeGraphQL(final GraphQLRequestDto request) {
    if (Objects.isNull(request)) {
      return buildErrorResponse(GraphQLConstant.MSG_ERR_NULL_REQUEST);
    }
    final String query = request.getQuery();
    if (Objects.isNull(query)) {
      return buildErrorResponse(GraphQLConstant.MSG_ERR_NULL_QUERY);
    }
    final String cleanQuery = query.trim();
    if (cleanQuery.isEmpty()) {
      return buildErrorResponse(GraphQLConstant.MSG_ERR_EMPTY_QUERY);
    }

    log.info(GraphQLConstant.LOG_START_GRAPHQL_EXECUTION, request.getOperationName());
    try {
      final Map<String, Object> data = dispatchQueryExecution(cleanQuery);
      log.info(GraphQLConstant.LOG_FINISH_GRAPHQL_EXECUTION);
      return GraphQLResponseDto.builder()
          .data(data)
          .errors(Collections.emptyList())
          .build();
    } catch (final Exception ex) {
      log.error(GraphQLConstant.LOG_ERR_GRAPHQL_EXECUTION, ex.getMessage(), ex);
      return buildErrorResponse(ex.getMessage());
    }
  }

  /**
   * Dispatches the parsed operation to the matching entity resolver.
   *
   * @param queryText raw query string
   * @return data map
   */
  public Map<String, Object> dispatchQueryExecution(final String queryText) {
    final Matcher matcher = GraphQLConstant.QUERY_OPERATION_PATTERN.matcher(queryText);
    final Map<String, Object> resultMap = new LinkedHashMap<>();
    while (matcher.find()) {
      final String opName = matcher.group(1);
      final String argsString = matcher.group(2);
      final String fieldsString = matcher.group(3);

      final Object opResult = resolveSingleOperation(opName, argsString, fieldsString);
      resultMap.put(opName, opResult);
    }
    return resultMap;
  }

  /**
   * Resolves a single GraphQL field operation (getById, list, count).
   *
   * @param opName operation name (e.g. getProduct, listProducts)
   * @param argsString raw arguments string
   * @param fieldsString requested field names
   * @return execution result
   */
  public Object resolveSingleOperation(final String opName, final String argsString, final String fieldsString) {
    if (opName.startsWith(GraphQLConstant.PREFIX_QUERY_BY_ID)) {
      return executeGetByIdOperation(opName, argsString, fieldsString);
    }
    if (opName.startsWith(GraphQLConstant.PREFIX_QUERY_COUNT)) {
      return executeCountOperation(opName);
    }
    if (opName.startsWith(GraphQLConstant.PREFIX_QUERY_LIST)) {
      return executeListOperation(opName, fieldsString);
    }
    return Collections.emptyMap();
  }

  /**
   * Executes a getById GraphQL query operation.
   *
   * @param opName operation name
   * @param argsString argument string containing ID
   * @param fieldsString requested field string
   * @return entity object or mapped data
   */
  public Object executeGetByIdOperation(final String opName, final String argsString, final String fieldsString) {
    final String entityName = opName.substring(GraphQLConstant.PREFIX_QUERY_BY_ID.length());
    final Class<?> entityClass = introspectorHelper.resolveEntityClassByName(entityName);
    if (Objects.isNull(entityClass)) {
      return null;
    }
    final UUID targetId = extractIdArgument(argsString);
    if (Objects.isNull(targetId)) {
      return null;
    }
    final Object entity = crudService.findById(entityClass, targetId);
    if (Objects.isNull(entity)) {
      return null;
    }
    return projectFields(entity, fieldsString);
  }

  /**
   * Executes a list query operation.
   *
   * @param opName operation name
   * @param fieldsString requested field string
   * @return list of entities or projections
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object executeListOperation(final String opName, final String fieldsString) {
    String entityName = opName.substring(GraphQLConstant.PREFIX_QUERY_LIST.length());
    if (entityName.endsWith(CommonConstant.PLURAL_S_SUFFIX)) {
      entityName = entityName.substring(CommonConstant.ZERO, entityName.length() - CommonConstant.ONE);
    }
    final Class<Object> entityClass = (Class<Object>) introspectorHelper.resolveEntityClassByName(entityName);
    if (Objects.isNull(entityClass)) {
      return Collections.emptyList();
    }
    final DynamicQueryRequestDto requestDto = DynamicQueryRequestDto.builder().build();
    return crudService.findAllMatching(entityClass, requestDto);
  }

  /**
   * Executes a count query operation.
   *
   * @param opName operation name
   * @return count integer
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object executeCountOperation(final String opName) {
    String entityName = opName.substring(GraphQLConstant.PREFIX_QUERY_COUNT.length());
    if (entityName.endsWith(CommonConstant.PLURAL_S_SUFFIX)) {
      entityName = entityName.substring(CommonConstant.ZERO, entityName.length() - CommonConstant.ONE);
    }
    final Class<Object> entityClass = (Class<Object>) introspectorHelper.resolveEntityClassByName(entityName);
    if (Objects.isNull(entityClass)) {
      return CommonConstant.ZERO;
    }
    final DynamicQueryRequestDto requestDto = DynamicQueryRequestDto.builder().build();
    return crudService.countMatching(entityClass, requestDto);
  }

  /**
   * Extracts target UUID from argument string using regex pattern.
   *
   * @param argsString arguments string
   * @return parsed UUID or null
   */
  public UUID extractIdArgument(final String argsString) {
    if (Objects.isNull(argsString)) {
      return null;
    }
    final Matcher matcher = GraphQLConstant.ARG_ID_PATTERN.matcher(argsString);
    if (matcher.find()) {
      return UUID.fromString(matcher.group(CommonConstant.ONE));
    }
    return null;
  }

  /**
   * Filters the entity fields based on requested field list to prevent over-fetching.
   *
   * @param entity target entity instance
   * @param fieldsString field names requested in GraphQL query
   * @return projected entity or map
   */
  public Object projectFields(final Object entity, final String fieldsString) {
    if (Objects.isNull(fieldsString)) {
      return entity;
    }
    final String trimmedFields = fieldsString.trim();
    if (trimmedFields.isEmpty()) {
      return entity;
    }
    final java.util.Set<String> allowedFields =
        new java.util.HashSet<>(List.of(trimmedFields.split(GraphQLConstant.REGEX_SPLIT_FIELDS)));
    allowedFields.add(CommonConstant.FIELD_ID);
    projectionHelper.filterObjectFields(entity, allowedFields);
    return entity;
  }

  /**
   * Constructs an error GraphQL response DTO with single error message.
   *
   * @param errorMessage error description
   * @return GraphQLResponseDto containing error
   */
  public GraphQLResponseDto buildErrorResponse(final String errorMessage) {
    return GraphQLResponseDto.builder()
        .data(null)
        .errors(Collections.singletonList(errorMessage))
        .build();
  }
}
