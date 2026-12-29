package io.github.natswarchuan.module.graphql.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.dto.DynamicQueryRequestDto;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.exception.UnauthorizedBusinessException;
import io.github.natswarchuan.module.graphql.constant.GraphQLConstant;
import io.github.natswarchuan.module.graphql.dto.GraphQLErrorExtensionDto;
import io.github.natswarchuan.module.graphql.dto.GraphQLParsedOperationDto;
import io.github.natswarchuan.module.graphql.dto.GraphQLRequestDto;
import io.github.natswarchuan.module.graphql.dto.GraphQLResponseDto;
import io.github.natswarchuan.module.graphql.util.GraphQLOperationArgsUtil;
import io.github.natswarchuan.module.graphql.util.GraphQLQueryGuardUtil;
import io.github.natswarchuan.module.graphql.util.GraphQLQueryIntrospectionUtil;
import io.github.natswarchuan.module.graphql.util.GraphQLQueryParserUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper executing GraphQL queries with balanced parsing, aliases, argument binding, caller-scoped
 * introspection, depth/complexity/operation caps, and mapped 401/403 error extensions.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class DynamicGraphQLExecutionHelper {

  private final GraphQLOperationContextHelper operationContextHelper;
  private final GraphQLSecurityEnforcementHelper securityEnforcementHelper;
  private final ControllerToApiProperties frameworkProperties;
  private final GraphQLMutationExecutionHelper mutationExecutionHelper;

  /** Backward-compatible constructor for tests without query-guard properties binding. */
  public DynamicGraphQLExecutionHelper(
      final GraphQLOperationContextHelper operationContextHelper,
      final GraphQLSecurityEnforcementHelper securityEnforcementHelper) {
    this(operationContextHelper, securityEnforcementHelper, null);
  }

  /** Primary DI constructor enforcing GraphQL depth, complexity, introspection, and mutations. */
  public DynamicGraphQLExecutionHelper(
      final GraphQLOperationContextHelper operationContextHelper,
      final GraphQLSecurityEnforcementHelper securityEnforcementHelper,
      final ControllerToApiProperties frameworkProperties) {
    this.operationContextHelper = operationContextHelper;
    this.securityEnforcementHelper = securityEnforcementHelper;
    this.frameworkProperties = frameworkProperties;
    this.mutationExecutionHelper =
        new GraphQLMutationExecutionHelper(
            operationContextHelper, securityEnforcementHelper, frameworkProperties);
  }

  /** Executes a GraphQL request payload with single-pass variable substitution. */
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
      GraphQLQueryGuardUtil.assertQueryWithinLimits(resolvedQuery, this.frameworkProperties);
      final Map<String, Object> data = dispatchQueryExecution(resolvedQuery);
      log.info(GraphQLConstant.LOG_FINISH_GRAPHQL_EXECUTION);
      return GraphQLResponseDto.builder().data(data).errors(Collections.emptyList()).build();
    } catch (final UnauthorizedBusinessException ex) {
      return buildSecurityErrorResponse(ex.getMessage(), StandardHttpStatus.UNAUTHORIZED.value());
    } catch (final AccessDeniedBusinessException ex) {
      return buildSecurityErrorResponse(ex.getMessage(), StandardHttpStatus.FORBIDDEN.value());
    } catch (final Exception ex) {
      log.error(GraphQLConstant.LOG_ERR_GRAPHQL_EXECUTION, ex.getMessage(), ex);
      return buildErrorResponse(io.github.natswarchuan.common.constant.ErrorConstant.MSG_INTERNAL_SERVER);
    }
  }

  /** Dispatches balanced parsed operations keyed by alias (or operation name). */
  public Map<String, Object> dispatchQueryExecution(final String queryText) {
    final List<GraphQLParsedOperationDto> operations =
        GraphQLQueryParserUtil.parseOperations(queryText, GraphQLConstant.MAX_GRAPHQL_OPERATIONS);
    final Map<String, Object> resultMap = new LinkedHashMap<>();
    for (final GraphQLParsedOperationDto op : operations) {
      final Object opResult =
          resolveSingleOperation(op.getOperationName(), op.getArgsString(), op.getFieldsString());
      resultMap.put(op.resolveResponseKey(), opResult);
    }
    return resultMap;
  }

  /** Resolves one GraphQL operation ({@code __schema}, {@code __type}, {@code get*}, {@code count*}, {@code list*}). */
  public Object resolveSingleOperation(
      final String opName, final String argsString, final String fieldsString) {
    final EntityMetadataIntrospectorHelper introspectorHelper =
        operationContextHelper.getIntrospectorHelper();
    if (Objects.equals(opName, GraphQLConstant.QUERY_INTROSPECTION_SCHEMA)) {
      GraphQLQueryGuardUtil.assertIntrospectionAllowed(this.frameworkProperties);
      return GraphQLQueryIntrospectionUtil.buildSchemaIntrospection(
          introspectorHelper, securityEnforcementHelper.getFieldSecurityMaskingHelper());
    }
    if (Objects.equals(opName, GraphQLConstant.QUERY_INTROSPECTION_TYPE)) {
      GraphQLQueryGuardUtil.assertIntrospectionAllowed(this.frameworkProperties);
      return GraphQLQueryIntrospectionUtil.resolveTypeIntrospection(
          introspectorHelper,
          argsString,
          securityEnforcementHelper.getFieldSecurityMaskingHelper());
    }
    if (opName.startsWith(GraphQLConstant.PREFIX_QUERY_BY_ID)) {
      return executeGetByIdOperation(opName, argsString, fieldsString);
    }
    if (opName.startsWith(GraphQLConstant.PREFIX_QUERY_COUNT)) {
      return executeCountOperation(opName, argsString);
    }
    if (opName.startsWith(GraphQLConstant.PREFIX_QUERY_LIST)) {
      return executeListOperation(opName, argsString, fieldsString);
    }
    if (mutationExecutionHelper.isMutationOperation(opName)) {
      return mutationExecutionHelper.executeMutation(opName, argsString, fieldsString);
    }
    return Collections.emptyMap();
  }

  /** Executes a single-record {@code get*} GraphQL query with ownership and projection. */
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

  /** Executes a {@code list*} query binding {@code page}/{@code size}/{@code sort}/{@code filter}. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object executeListOperation(
      final String opName, final String argsString, final String fieldsString) {
    final String entityName = resolvePluralEntityName(opName, GraphQLConstant.PREFIX_QUERY_LIST);
    final Class<Object> entityClass =
        (Class<Object>)
            operationContextHelper.getIntrospectorHelper().resolveEntityClassByName(entityName);
    if (Objects.isNull(entityClass)) {
      return Collections.emptyList();
    }
    securityEnforcementHelper.evaluateReadAccess(entityClass, CommonConstant.METHOD_GET_ALL);
    final DynamicQueryRequestDto requestDto = buildListQueryFromArgs(argsString);
    final DynamicQueryRequestDto securedDto =
        securityEnforcementHelper.secureQueryRequest(entityClass, requestDto);
    io.github.natswarchuan.core.util.QueryGuardrailEnforcerUtil.enforceQueryRequestGuardrails(
        securedDto, this.frameworkProperties);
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

  /** Executes a {@code count*} query honoring optional {@code filter} argument. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Object executeCountOperation(final String opName, final String argsString) {
    final String entityName = resolvePluralEntityName(opName, GraphQLConstant.PREFIX_QUERY_COUNT);
    final Class<Object> entityClass =
        (Class<Object>)
            operationContextHelper.getIntrospectorHelper().resolveEntityClassByName(entityName);
    if (Objects.isNull(entityClass)) {
      return CommonConstant.ZERO;
    }
    securityEnforcementHelper.evaluateReadAccess(entityClass, CommonConstant.METHOD_COUNT);
    final DynamicQueryRequestDto requestDto = buildListQueryFromArgs(argsString);
    final DynamicQueryRequestDto securedDto =
        securityEnforcementHelper.secureQueryRequest(entityClass, requestDto);
    io.github.natswarchuan.core.util.QueryGuardrailEnforcerUtil.enforceQueryRequestGuardrails(
        securedDto, this.frameworkProperties);
    return operationContextHelper.getCrudService().countMatching(entityClass, securedDto);
  }

  /** Builds a bounded {@link DynamicQueryRequestDto} from GraphQL list/count arguments. */
  public DynamicQueryRequestDto buildListQueryFromArgs(final String argsString) {
    return GraphQLOperationArgsUtil.buildListQueryFromArgs(argsString);
  }

  /** Extracts normalized singular entity name from prefixed plural GraphQL operation name. */
  public String resolvePluralEntityName(final String opName, final String prefix) {
    return GraphQLOperationArgsUtil.resolvePluralEntityName(opName, prefix);
  }

  /** Extracts target UUID from GraphQL arguments string. */
  public UUID extractIdArgument(final String argsString) {
    return GraphQLOperationArgsUtil.extractIdArgument(argsString);
  }

  /** Projects a single entity onto a detached copy retaining only requested fields. */
  public <T> T projectFields(final T entity, final String fieldsString) {
    final Set<String> allowedFields =
        GraphQLQueryIntrospectionUtil.parseAllowedFieldSet(fieldsString);
    if (Objects.isNull(allowedFields)) {
      return entity;
    }
    return operationContextHelper.getProjectionHelper().createProjectedCopy(entity, allowedFields);
  }

  /** Projects each entity inside a GraphQL {@code list*} response cleanly. */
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

  /** Builds a single-error {@link GraphQLResponseDto}. */
  public GraphQLResponseDto buildErrorResponse(final String errorMessage) {
    return GraphQLResponseDto.builder()
        .data(null)
        .errors(Collections.singletonList(errorMessage))
        .build();
  }

  /** Builds a security error response preserving {@code errors} plus mapped HTTP status. */
  public GraphQLResponseDto buildSecurityErrorResponse(
      final String errorMessage, final int httpStatus) {
    return GraphQLResponseDto.builder()
        .data(null)
        .errors(Collections.singletonList(errorMessage))
        .extensions(GraphQLErrorExtensionDto.builder().httpStatus(httpStatus).build())
        .build();
  }
}
