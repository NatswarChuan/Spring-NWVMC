package io.github.natswarchuan.module.graphql.controller;

import io.github.natswarchuan.core.annotation.AutoBody;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.module.graphql.constant.GraphQLConstant;
import io.github.natswarchuan.module.graphql.dto.GraphQLRequestDto;
import io.github.natswarchuan.module.graphql.dto.GraphQLResponseDto;
import io.github.natswarchuan.module.graphql.helper.DynamicGraphQLExecutionHelper;
import io.github.natswarchuan.module.graphql.helper.DynamicGraphQLSchemaGeneratorHelper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * REST controller serving dynamic GraphQL schema introspection and query execution.
 *
 * <p>Pure Java controller declaring zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@AutoRestController(path = "/api/v1/graphql")
@Tag(name = "Dynamic GraphQL Engine", description = "Endpoints for introspection and unified query execution across auto-generated GraphQL schemas")
@RequiredArgsConstructor
public class GraphQLDynamicApiController {

  private final DynamicGraphQLExecutionHelper executionHelper;
  private final DynamicGraphQLSchemaGeneratorHelper schemaGeneratorHelper;

  /**
   * Generates and returns the complete GraphQL Schema Definition Language (SDL) string.
   *
   * @return GraphQL SDL schema document
   */
  @AutoGet("/schema")
  @Operation(
      summary = "Get Auto-Generated GraphQL SDL Schema",
      description = "Generates and exports the complete GraphQL Schema Definition Language (SDL) for all discovered entities"
  )
  public String getGraphQLSchema() {
    log.info(GraphQLConstant.LOG_SCHEMA_REQUEST);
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
   * @return HTML page string
   */
  @AutoGet("/explorer")
  @Operation(
      summary = "Get Interactive GraphQL Explorer Dashboard",
      description = "Renders the browser-based GraphQL query editor and schema explorer interface"
  )
  public String getGraphQLExplorer() {
    return "<!DOCTYPE html><html><head><title>Spring-NWVMC GraphQL Explorer</title></head><body><h1>Spring-NWVMC GraphQL Explorer</h1></body></html>";
  }

  /**
   * Executes a GraphQL query or mutation payload against dynamically loaded entity services.
   *
   * @param request query body containing GraphQL statement and optional variables
   * @return GraphQL execution result carrying data or errors
   */
  @AutoPost
  @Operation(
      summary = "Execute Dynamic GraphQL Query",
      description = "Executes structured query or mutation payload against in-memory compiled schema"
  )
  public GraphQLResponseDto executeGraphQLQuery(@AutoBody final GraphQLRequestDto request) {
    log.info(GraphQLConstant.LOG_START_QUERY_EXECUTION, request.getQuery());
    final GraphQLResponseDto response = executionHelper.executeGraphQL(request);
    log.info(GraphQLConstant.LOG_FINISH_QUERY_EXECUTION);
    return response;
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
