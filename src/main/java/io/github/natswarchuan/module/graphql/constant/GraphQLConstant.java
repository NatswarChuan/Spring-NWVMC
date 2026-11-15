package io.github.natswarchuan.module.graphql.constant;

import io.github.natswarchuan.common.constant.CommonConstant;
import java.util.regex.Pattern;

/**
 * Constants defining endpoints, query keywords, scalar types, and messages for Dynamic GraphQL.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class GraphQLConstant {

  private GraphQLConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Unified endpoint for executing GraphQL queries and mutations. */
  public static final String PATH_GRAPHQL = "/graphql";

  /** Endpoint exposing the dynamically generated GraphQL Schema Definition Language (SDL). */
  public static final String PATH_GRAPHQL_SCHEMA = "/graphql/schema";

  /** Endpoint providing interactive GraphQL schema explorer interface. */
  public static final String PATH_GRAPHQL_EXPLORER = "/graphql/explorer";

  /** Root query prefix for fetching an entity by its identifier. */
  public static final String PREFIX_QUERY_BY_ID = "get";

  /** Root query prefix for listing entities with filter and pagination. */
  public static final String PREFIX_QUERY_LIST = "list";

  /** Root query prefix for counting entity records. */
  public static final String PREFIX_QUERY_COUNT = "count";

  /** GraphQL scalar type representing unique identifiers. */
  public static final String SCALAR_ID = "ID";

  /** GraphQL scalar type representing text strings. */
  public static final String SCALAR_STRING = "String";

  /** GraphQL scalar type representing integers. */
  public static final String SCALAR_INT = "Int";

  /** GraphQL scalar type representing floating point numbers. */
  public static final String SCALAR_FLOAT = "Float";

  /** GraphQL scalar type representing boolean flags. */
  public static final String SCALAR_BOOLEAN = "Boolean";

  /** Keyword identifying GraphQL Query operations. */
  public static final String KEYWORD_QUERY = "query";

  /** Keyword identifying GraphQL Mutation operations. */
  public static final String KEYWORD_MUTATION = "mutation";

  /** Error code when GraphQL query string is empty or invalid. */
  public static final String ERR_EMPTY_GRAPHQL_QUERY = "error.graphql.empty_query";

  /** Error code when target entity in GraphQL query is unknown. */
  public static final String ERR_UNKNOWN_GRAPHQL_TARGET = "error.graphql.unknown_target";

  /** Log message starting GraphQL execution. */
  public static final String LOG_START_GRAPHQL_EXECUTION = "Starting GraphQL execution: operationName={}";

  /** Log message completing GraphQL execution. */
  public static final String LOG_FINISH_GRAPHQL_EXECUTION = "Finished GraphQL execution successfully";

  /** Log message on receiving schema request. */
  public static final String LOG_SCHEMA_REQUEST = "Received request for GraphQL Schema SDL";

  /** Log message starting GraphQL query execution. */
  public static final String LOG_START_QUERY_EXECUTION = "Starting GraphQL query execution: query={}";

  /** Log message finishing GraphQL query execution. */
  public static final String LOG_FINISH_QUERY_EXECUTION = "Finished GraphQL query execution successfully";

  /** Pre-compiled regex pattern matching GraphQL query operations. */
  public static final Pattern QUERY_OPERATION_PATTERN =
      Pattern.compile("(\\w+)\\s*(?:\\(([^)]*)\\))?\\s*\\{([^}]*)\\}");

  /** Pre-compiled regex pattern extracting UUID id arguments from GraphQL queries. */
  public static final Pattern ARG_ID_PATTERN =
      Pattern.compile("id\\s*:\\s*[\"']?([0-9a-fA-F-]+)[\"']?");

  /** Regex pattern splitting requested GraphQL field names by whitespace or comma. */
  public static final String REGEX_SPLIT_FIELDS = "[\\s,]+";

  /** Error message when GraphQL request DTO is null. */
  public static final String MSG_ERR_NULL_REQUEST = "GraphQL request cannot be null";

  /** Error message when GraphQL query string is null. */
  public static final String MSG_ERR_NULL_QUERY = "GraphQL query string cannot be null";

  /** Error message when GraphQL query string is empty. */
  public static final String MSG_ERR_EMPTY_QUERY = "GraphQL query cannot be empty";

  /** Log message when GraphQL execution throws an exception. */
  public static final String LOG_ERR_GRAPHQL_EXECUTION = "GraphQL execution failed: {}";
}

