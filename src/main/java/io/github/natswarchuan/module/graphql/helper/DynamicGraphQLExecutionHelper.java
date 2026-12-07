package io.github.natswarchuan.module.graphql.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.module.graphql.constant.GraphQLConstant;
import io.github.natswarchuan.module.graphql.dto.GraphQLRequestDto;
import io.github.natswarchuan.module.graphql.dto.GraphQLResponseDto;
import io.github.natswarchuan.module.graphql.util.GraphQLQueryIntrospectionUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper component executing GraphQL queries dynamically against framework entities and services.
 *
 * <p>Supports variable substitution, {@code __schema}/{@code __type} introspection, and
 * zero-mutation sparse field projection across {@code get*} and {@code list*} operations.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicGraphQLExecutionHelper {

  private final GraphQLOperationContextHelper operationContextHelper;
  private final GraphQLSecurityEnforcementHelper securityEnforcementHelper;

  /**
   * Executes a GraphQL request payload with variable substitution and returns a standard GraphQL
   * response.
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
    final String resolvedQuery =
        GraphQLQueryIntrospectionUtil.substituteVariables(cleanQuery, request.getVariables());
    log.info(GraphQLConstant.LOG_START_GRAPHQL_EXECUTION, request.getOperationName());
    try {
      final Map<String, Object> data = dispatchQueryExecution(resolvedQuery);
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
   * Dispatches parsed operations in the GraphQL query string to matching entity resolvers.
   *
   * @param queryText variable-resolved GraphQL query string
   * @return operation result map keyed by operation field name
   */
  public Map<String, Object> dispatchQueryExecution(final String queryText) {
    final Matcher matcher = GraphQLConstant.QUERY_OPERATION_PATTERN.matcher(queryText);
    final Map<String, Object> resultMap = new LinkedHashMap<>();
    while (matcher.find()) {
      final String opName = matcher.group(CommonConstant.ONE);
      final String argsString = matcher.group(CommonConstant.TWO);
      final String fieldsString = matcher.group(CommonConstant.THREE);
      final Object opResult = resolveSingleOperation(opName, argsString, fieldsString);
      resultMap.put(opName, opResult);
    }
    return resultMap;
  }

  /**
   * Resolves a single GraphQL operation ({@code __schema}, {@code __type}, {@code get*}, {@code
   * count*}, {@code list*}).
   *
   * @param opName operation field name
   * @param argsString raw arguments clause
   * @param fieldsString requested selection field names
   * @return execution result
   */
  public Object resolveSingleOperation(
      final String opName, final String argsString, final String fieldsString) {
    final EntityMetadataIntrospectorHelper introspectorHelper =
        operationContextHelper.getIntrospectorHelper();
    if (Objects.equals(opName, GraphQLConstant.QUERY_INTROSPECTION_SCHEMA)) {
      return GraphQLQueryIntrospectionUtil.buildSchemaIntrospection(introspectorHelper);
    }
    if (Objects.equals(opName, GraphQLConstant.QUERY_INTROSPECTION_TYPE)) {
      return GraphQLQueryIntrospectionUtil.resolveTypeIntrospection(introspectorHelper, argsString);
    }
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
   * Executes a single-record {@code get*} GraphQL query with ownership assertions, snapshot
   * isolation, field masking, and sparse projection.
   *
   * @param opName operation name
   * @param argsString argument string containing UUID {@code id}
   * @param fieldsString requested field selection string
   * @return detached projected entity or {@code null}
   */
  public Object executeGetByIdOperation(
      final String opName, final String argsString, final String fieldsString) {
    final String entityName = opName.substring(GraphQLConstant.PREFIX_QUERY_BY_ID.length());
    final Class<?> entityClass =
        operationContextHelper.getIntrospectorHelper().resolveEntityClassByName(entityName);
    if (Objects.isNull(entityClass)) {
      return null;
    }
    securityEnforcementHelper.evaluateReadAccess(entityClass, CommonConstant.METHOD_GET_BY_ID);
    final UUID targetId = extractIdArgument(argsString);
    if (Objects.isNull(targetId)) {
      return null;
    }
    final Object entity = operationContextHelper.getCrudService().findById(entityClass, targetId);
    if (Objects.isNull(entity)) {
      return null;
    }
    final Object sanitized =
        securityEnforcementHelper.assertAndSanitizeSingleEntity(
            entity,
            entityClass,
            operationContextHelper.getProjectionHelper().getCloneSnapshotHelper());
    return projectFields(sanitized, fieldsString);
  }

  /**
   * Executes a {@code list*} GraphQL query with tenant/RLS scoping, snapshot isolation, field
   * masking, and sparse projection.
   *
   * @param opName operation name
   * @param fieldsString requested field selection string
   * @return list of detached projected entities
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object executeListOperation(final String opName, final String fieldsString) {
    final String entityName = resolvePluralEntityName(opName, GraphQLConstant.PREFIX_QUERY_LIST);
    final Class<Object> entityClass =
        (Class<Object>)
            operationContextHelper.getIntrospectorHelper().resolveEntityClassByName(entityName);
    if (Objects.isNull(entityClass)) {
      return Collections.emptyList();
    }
    securityEnforcementHelper.evaluateReadAccess(entityClass, CommonConstant.METHOD_GET_ALL);
    final DynamicQueryRequestDto requestDto =
        DynamicQueryRequestDto.builder()
            .page(CommonConstant.DEFAULT_PAGE_NUMBER)
            .size(CommonConstant.MAX_PAGE_SIZE)
            .build();
    final DynamicQueryRequestDto securedDto =
        securityEnforcementHelper.secureQueryRequest(entityClass, requestDto);
    final PageResponse<Object> pageResponse =
        operationContextHelper.getCrudService().findPage(entityClass, securedDto);
    if (Objects.isNull(pageResponse)) {
      return Collections.emptyList();
    }
    final List<Object> sanitizedRecords =
        securityEnforcementHelper.sanitizeEntityList(
            pageResponse.getContent(),
            operationContextHelper.getProjectionHelper().getCloneSnapshotHelper());
    return projectListFields(sanitizedRecords, fieldsString);
  }

  /** Executes a count* GraphQL query operation constrained by RBAC, tenant and RLS policies. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object executeCountOperation(final String opName) {
    final String entityName = resolvePluralEntityName(opName, GraphQLConstant.PREFIX_QUERY_COUNT);
    final Class<Object> entityClass =
        (Class<Object>)
            operationContextHelper.getIntrospectorHelper().resolveEntityClassByName(entityName);
    if (Objects.isNull(entityClass)) {
      return CommonConstant.ZERO;
    }
    securityEnforcementHelper.evaluateReadAccess(entityClass, CommonConstant.METHOD_COUNT);
    final DynamicQueryRequestDto requestDto = DynamicQueryRequestDto.builder().build();
    final DynamicQueryRequestDto securedDto =
        securityEnforcementHelper.secureQueryRequest(entityClass, requestDto);
    return operationContextHelper.getCrudService().countMatching(entityClass, securedDto);
  }

  /**
   * Extracts normalized singular entity name from prefixed plural GraphQL operation name.
   *
   * @param opName full GraphQL operation name
   * @param prefix operation prefix such as {@code list} or {@code count}
   * @return resolved entity simple name candidate
   */
  public String resolvePluralEntityName(final String opName, final String prefix) {
    final String raw = opName.substring(prefix.length());
    if (raw.endsWith(CommonConstant.PLURAL_S_SUFFIX)) {
      return raw.substring(CommonConstant.ZERO, raw.length() - CommonConstant.ONE);
    }
    return raw;
  }

  /**
   * Extracts target UUID from GraphQL arguments string.
   *
   * @param argsString arguments string
   * @return parsed UUID or {@code null}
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
   * Projects a single entity onto a detached copy retaining only requested fields without mutating
   * cached instances.
   *
   * @param <T> entity type
   * @param entity source entity instance
   * @param fieldsString requested GraphQL field selection
   * @return projected detached copy or untouched entity when no subset is specified
   */
  public <T> T projectFields(final T entity, final String fieldsString) {
    final Set<String> allowedFields =
        GraphQLQueryIntrospectionUtil.parseAllowedFieldSet(fieldsString);
    if (Objects.isNull(allowedFields)) {
      return entity;
    }
    return operationContextHelper.getProjectionHelper().createProjectedCopy(entity, allowedFields);
  }

  /**
   * Projects every entity inside a GraphQL {@code list*} result without mutating cached originals.
   *
   * @param <T> entity type
   * @param entities matching entity list
   * @param fieldsString requested GraphQL field selection
   * @return projected entity list
   */
  public <T> List<T> projectListFields(final List<T> entities, final String fieldsString) {
    final Set<String> allowedFields =
        GraphQLQueryIntrospectionUtil.parseAllowedFieldSet(fieldsString);
    if (Objects.isNull(allowedFields)) {
      return entities;
    }
    final List<T> projected = new ArrayList<>();
    for (final T entity : entities) {
      projected.add(
          operationContextHelper.getProjectionHelper().createProjectedCopy(entity, allowedFields));
    }
    return projected;
  }

  /**
   * Constructs an error GraphQL response DTO with a single error message.
   *
   * @param errorMessage error description
   * @return {@link GraphQLResponseDto} carrying error entry
   */
  public GraphQLResponseDto buildErrorResponse(final String errorMessage) {
    return GraphQLResponseDto.builder()
        .data(null)
        .errors(Collections.singletonList(errorMessage))
        .build();
  }
}
