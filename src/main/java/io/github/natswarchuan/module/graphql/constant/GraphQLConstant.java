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

  /** Positive lookahead word-boundary suffix preventing partial GraphQL variable name collisions. */
  public static final String REGEX_VARIABLE_BOUNDARY = "(?![A-Za-z0-9_])";

  /** Raw backslash character literal escaped inside GraphQL string literals. */
  public static final String CHAR_BACKSLASH = "\\";

  /** Escaped backslash sequence inside serialized GraphQL string literals. */
  public static final String ESCAPED_BACKSLASH = "\\\\";

  /** Escaped double-quote sequence inside serialized GraphQL string literals. */
  public static final String ESCAPED_QUOTE = "\\\"";

  /** Escaped newline sequence inside serialized GraphQL string literals. */
  public static final String ESCAPED_NEWLINE = "\\n";

  /** Raw carriage-return literal escaped inside serialized GraphQL string literals. */
  public static final String CHAR_CR = "\r";

  /** Escaped carriage-return sequence inside serialized GraphQL string literals. */
  public static final String ESCAPED_CR = "\\r";

  /** Raw tab character literal escaped inside serialized GraphQL string literals. */
  public static final String CHAR_TAB = "\t";

  /** Escaped tab sequence inside serialized GraphQL string literals. */
  public static final String ESCAPED_TAB = "\\t";

  /** Error message when GraphQL request DTO is null. */
  public static final String MSG_ERR_NULL_REQUEST = "GraphQL request cannot be null";

  /** Error code emitted when GraphQL mutations are invoked while disabled. */
  public static final String ERR_MUTATIONS_DISABLED = "error.graphql.mutations_disabled";

  /** Error message when GraphQL query string is null. */
  public static final String MSG_ERR_NULL_QUERY = "GraphQL query string cannot be null";

  /** Error message when GraphQL query string is empty. */
  public static final String MSG_ERR_EMPTY_QUERY = "GraphQL query cannot be empty";

  /** Log message when GraphQL execution throws an exception. */
  public static final String LOG_ERR_GRAPHQL_EXECUTION = "GraphQL execution failed: {}";

  /** Prefix identifying GraphQL query variables for request parameter substitution. */
  public static final String VARIABLE_PREFIX = "$";

  /** Regex quote prefix escaping literal regex meta-characters during variable substitution. */
  public static final String CHAR_DOUBLE_QUOTE = "\"";

  /** Opening curly brace character delimiting GraphQL selection blocks. */
  public static final char CHAR_OPEN_BRACE = '{';

  /** Closing curly brace character delimiting GraphQL selection blocks. */
  public static final char CHAR_CLOSE_BRACE = '}';

  /** Introspection query operation name returning all registered GraphQL object types. */
  public static final String QUERY_INTROSPECTION_SCHEMA = "__schema";

  /** Introspection query operation name inspecting a single GraphQL type. */
  public static final String QUERY_INTROSPECTION_TYPE = "__type";

  /** Argument name extracting target type name during {@code __type} introspection. */
  public static final String ARG_NAME_KEY = "name";

  /** Compiled regex extracting type name argument from {@code __type(name: "...")}. */
  public static final Pattern ARG_NAME_PATTERN =
      Pattern.compile("name\\s*:\\s*[\"']([\\w]+)[\"']");

  /** Introspection response field key containing type descriptor entries. */
  public static final String INTROSPECTION_KEY_TYPES = "types";

  /** Introspection type descriptor key containing type name. */
  public static final String INTROSPECTION_KEY_NAME = "name";

  /** Introspection type descriptor key containing table name. */
  public static final String INTROSPECTION_KEY_TABLE = "tableName";

  /** Introspection type descriptor key containing declared basic field list. */
  public static final String INTROSPECTION_KEY_FIELDS = "fields";

  /** Maximum number of top-level GraphQL operations permitted per single request document. */
  public static final int MAX_GRAPHQL_OPERATIONS = 5;

  /** Regex matching single-pass GraphQL {@code $variable} references without double substitution. */
  public static final Pattern VARIABLE_TOKEN_PATTERN =
      Pattern.compile("\\$([A-Za-z_][A-Za-z0-9_]*)");

  /** Regex matching an optional GraphQL {@code alias:} prefix on an operation name. */
  public static final Pattern ALIAS_PREFIX_PATTERN =
      Pattern.compile("^([A-Za-z_][A-Za-z0-9_]*)\\s*:\\s*([A-Za-z_][A-Za-z0-9_]*)$");

  /** GraphQL list argument name for zero-based page index. */
  public static final String ARG_PAGE = "page";

  /** GraphQL list argument name for page size. */
  public static final String ARG_SIZE = "size";

  /** GraphQL list argument name for sort field. */
  public static final String ARG_SORT = "sort";

  /** GraphQL list argument name for sort direction. */
  public static final String ARG_DIR = "dir";

  /** GraphQL argument name for filter expression string. */
  public static final String ARG_FILTER = "filter";

  /** Opening parenthesis delimiting GraphQL argument lists. */
  public static final char CHAR_OPEN_PAREN = '(';

  /** Closing parenthesis delimiting GraphQL argument lists. */
  public static final char CHAR_CLOSE_PAREN = ')';

  /** Single-character colon separating alias from operation field name. */
  public static final char CHAR_COLON = ':';

  /** Formatted non-PII diagnostic summary for incoming GraphQL queries. */
  public static final String FORMAT_QUERY_SUMMARY = "%s [len=%d,hash=%s]";

  /** Error message returned when a document exceeds maximum permitted operations. */
  public static final String MSG_TOO_MANY_OPERATIONS =
      "GraphQL request exceeds maximum allowed operations";

  /** Error message logged when GraphQL execution receives a null request body. */
  public static final String LOG_START_NULL_QUERY =
      "Starting GraphQL query execution with null request payload";

  /** Mutation prefix for creating an entity. */
  public static final String PREFIX_MUTATION_CREATE = "create";

  /** Mutation prefix for updating an entity. */
  public static final String PREFIX_MUTATION_UPDATE = "update";

  /** Mutation prefix for deleting an entity. */
  public static final String PREFIX_MUTATION_DELETE = "delete";

  /** Mutation argument name carrying JSON input payload. */
  public static final String ARG_INPUT = "input";

  /** SDL opening block for optional Root Mutation type. */
  public static final String SDL_MUTATION_OPEN = "type Mutation {\n";

  /** SDL closing block for optional Root Mutation type. */
  public static final String SDL_MUTATION_CLOSE = "}\n\n";

  /** SDL fragment for create mutation input signature. */
  public static final String SDL_MUTATION_CREATE_INPUT = "(input: ";

  /** SDL fragment for update mutation id/input signature. */
  public static final String SDL_MUTATION_UPDATE_INPUT = "(id: ID!, input: ";

  /** SDL fragment closing required input type signature. */
  public static final String SDL_MUTATION_INPUT_SUFFIX = "Input!): ";

  /** SDL fragment for delete mutation signature. */
  public static final String SDL_MUTATION_DELETE_SIGNATURE = "(id: ID!): Boolean\n";

  /** Leading indentation prefix used inside generated GraphQL SDL blocks. */
  public static final String SDL_INDENT = "  ";
}

