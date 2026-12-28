package io.github.natswarchuan.module.graphql.controller;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import io.github.natswarchuan.common.util.SurfaceAccessGuardrailUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.github.natswarchuan.module.graphql.constant.GraphQLConstant;
import io.github.natswarchuan.module.graphql.dto.GraphQLErrorExtensionDto;
import io.github.natswarchuan.module.graphql.dto.GraphQLRequestDto;
import io.github.natswarchuan.module.graphql.dto.GraphQLResponseDto;
import io.github.natswarchuan.module.graphql.helper.DynamicGraphQLExecutionHelper;
import io.github.natswarchuan.module.graphql.helper.DynamicGraphQLSchemaGeneratorHelper;
import io.github.natswarchuan.module.graphql.util.GraphQLQueryGuardUtil;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * REST controller serving dynamic GraphQL schema introspection and query execution.
 *
 * <p>Pure Java controller declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@AutoRestController(path = "/api/v1/graphql")
@Tag(name = OpenApiConstant.TAG_GRAPHQL, description = OpenApiConstant.TAG_GRAPHQL_DESC)
public class GraphQLDynamicApiController {

  private final DynamicGraphQLExecutionHelper executionHelper;
  private final DynamicGraphQLSchemaGeneratorHelper schemaGeneratorHelper;
  private final ControllerToApiProperties frameworkProperties;

  /** Backward-compatible constructor for unit tests without properties binding. */
  public GraphQLDynamicApiController(
      final DynamicGraphQLExecutionHelper executionHelper,
      final DynamicGraphQLSchemaGeneratorHelper schemaGeneratorHelper) {
    this(executionHelper, schemaGeneratorHelper, null);
  }

  /** Primary DI constructor enforcing GraphQL introspection and Studio surface policies. */
  public GraphQLDynamicApiController(
      final DynamicGraphQLExecutionHelper executionHelper,
      final DynamicGraphQLSchemaGeneratorHelper schemaGeneratorHelper,
      final ControllerToApiProperties frameworkProperties) {
    this.executionHelper = executionHelper;
    this.schemaGeneratorHelper = schemaGeneratorHelper;
    this.frameworkProperties = frameworkProperties;
  }

  /**
   * Generates and returns the complete GraphQL Schema Definition Language (SDL) string.
   *
   * @return GraphQL SDL schema document
   */
  @AutoGet("/schema")
  @Operation(
      summary = OpenApiConstant.OP_GRAPHQL_SCHEMA_SUMMARY,
      description = OpenApiConstant.OP_GRAPHQL_SCHEMA_DESC)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_200_CODE,
        description = OpenApiConstant.RESPONSE_200_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_401_CODE,
        description = OpenApiConstant.RESPONSE_401_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_500_CODE,
        description = OpenApiConstant.RESPONSE_500_DESC)
  })
  public String getGraphQLSchema() {
    log.info(GraphQLConstant.LOG_SCHEMA_REQUEST);
    GraphQLQueryGuardUtil.assertIntrospectionAllowed(this.frameworkProperties);
    return schemaGeneratorHelper.generateSchemaSdl();
  }

  /**
   * Alias method for retrieving the complete GraphQL Schema Definition Language (SDL) string.
   *
   * @return GraphQL SDL schema document
   */
  public String getGraphqlSchema() {
    return getGraphQLSchema();
  }

  /**
   * Renders the interactive GraphQL Explorer HTML dashboard.
   *
   * <p>Hidden from Swagger UI because this endpoint serves an interactive HTML console rather than
   * a REST JSON contract.
   *
   * @return HTML page string
   */
  @Hidden
  @AutoGet("/explorer")
  public String getGraphQLExplorer() {
    SurfaceAccessGuardrailUtil.assertStudioAndAdminAccess(this.frameworkProperties);
    GraphQLQueryGuardUtil.assertIntrospectionAllowed(this.frameworkProperties);
    return CommonConstant.STR_DOCTYPE_HTML_HTML_HEAD_TITLE_SPRING;
  }

  /**
   * Executes a GraphQL query or mutation payload against dynamically loaded entity services.
   *
   * @param request query body containing GraphQL statement and optional variables
   * @return GraphQL execution result carrying data or errors
   */
  @AutoPost
  @Operation(
      summary = OpenApiConstant.OP_GRAPHQL_EXEC_SUMMARY,
      description = OpenApiConstant.OP_GRAPHQL_EXEC_DESC)
  @ApiResponses({
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_200_CODE,
        description = OpenApiConstant.RESPONSE_200_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_400_CODE,
        description = OpenApiConstant.RESPONSE_400_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_401_CODE,
        description = OpenApiConstant.RESPONSE_401_DESC),
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = OpenApiConstant.RESPONSE_500_CODE,
        description = OpenApiConstant.RESPONSE_500_DESC)
  })
  public GraphQLResponseDto executeGraphQLQuery(@AutoBody final GraphQLRequestDto request) {
    if (Objects.isNull(request)) {
      log.info(GraphQLConstant.LOG_START_NULL_QUERY);
      return executionHelper.executeGraphQL(null);
    }
    final String safeOp = Objects.requireNonNullElse(request.getOperationName(), CommonConstant.STR_UNKNOWN);
    final String queryText = Objects.requireNonNullElse(request.getQuery(), CommonConstant.EMPTY_STRING);
    final String summary =
        String.format(
            GraphQLConstant.FORMAT_QUERY_SUMMARY,
            safeOp,
            queryText.length(),
            Integer.toHexString(queryText.hashCode()));
    log.info(GraphQLConstant.LOG_START_QUERY_EXECUTION, summary);
    final GraphQLResponseDto response = executionHelper.executeGraphQL(request);
    final DynamicHttpResponse httpResponse = SpringRuntimeBridge.getCurrentHttpResponse();
    applyErrorExtensionStatus(httpResponse, response.getExtensions());
    log.info(GraphQLConstant.LOG_FINISH_QUERY_EXECUTION);
    return response;
  }

  /** Applies GraphQL extension HTTP status onto the servlet response when present. */
  public void applyErrorExtensionStatus(
      final DynamicHttpResponse httpResponse, final GraphQLErrorExtensionDto ext) {
    if (Objects.isNull(httpResponse)) {
      return;
    }
    if (Objects.isNull(ext)) {
      return;
    }
    if (Objects.nonNull(ext.getHttpStatus())) {
      httpResponse.setStatus(ext.getHttpStatus());
    }
  }

  /**
   * Alias method executing GraphQL query payload.
   *
   * @param request query body
   * @return execution result
   */
  public GraphQLResponseDto executeGraphqlQuery(@AutoBody final GraphQLRequestDto request) {
    return executeGraphQLQuery(request);
  }
}
