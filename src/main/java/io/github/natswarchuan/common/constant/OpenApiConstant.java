package io.github.natswarchuan.common.constant;

import io.swagger.v3.oas.models.PathItem;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Centralized constants for OpenAPI 3.0 documentation and Swagger UI specifications.
 *
 * <p>Eliminates string literals across all {@code @Tag}, {@code @Operation},
 * {@code @Schema}, and {@code @Parameter} annotations.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-02
 */
public final class OpenApiConstant {

  private OpenApiConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Application title displayed in OpenAPI documentation. */
  public static final String API_TITLE = "Spring-NWVMC Enterprise Framework";

  /** Comprehensive system description displayed in Swagger UI. */
  public static final String API_DESCRIPTION =
      "Zero-Boilerplate Spring Boot 3 JPA Framework leveraging Java Dynamic Proxy to automatically "
          + "expose full RESTful CRUD, Dynamic Relationship Filtering, Sorting, and Keyset Pagination.";

  /** Description for the business status code field in {@code ApiResponse}. */
  public static final String SCHEMA_CODE_DESC = "Business status code of the API response";

  /** Example value for the business status code field. */
  public static final String SCHEMA_CODE_EXAMPLE = "SUCCESS";

  /** Description for the human-readable message field in {@code ApiResponse}. */
  public static final String SCHEMA_MESSAGE_DESC = "Human-readable localized response message";

  /** Example value for the localized message field. */
  public static final String SCHEMA_MESSAGE_EXAMPLE = "Operation completed successfully";

  /** Description for the payload data field in {@code ApiResponse}. */
  public static final String SCHEMA_DATA_DESC = "Response payload data";

  /** Description for the unique request trace identifier field in {@code ApiResponse}. */
  public static final String SCHEMA_TRACE_ID_DESC = "Unique request trace identifier (UUIDv7)";

  /** Example value for the UUIDv7 trace identifier. */
  public static final String SCHEMA_TRACE_ID_EXAMPLE = "0192f0a1-7b2a-7d1e-8e3b-9a4f6c8d2e1a";

  /** Description for the response timestamp field in {@code ApiResponse}. */
  public static final String SCHEMA_TIMESTAMP_DESC =
      "Response generation timestamp in ISO-8601 UTC (LocalDateTime without trailing 'Z')";

  /** Example value for the response timestamp field. */
  public static final String SCHEMA_TIMESTAMP_EXAMPLE = "2026-11-02T13:50:00.000";

  /** Description for the items list in paginated responses. */
  public static final String SCHEMA_PAGE_CONTENT_DESC = "List of items in the current page";

  /** Description for the zero-based current page index. */
  public static final String SCHEMA_PAGE_NUMBER_DESC = "Zero-based current page index";

  /** Example value for the current page index. */
  public static final String SCHEMA_PAGE_NUMBER_EXAMPLE = "0";

  /** Description for the maximum allowable records per page. */
  public static final String SCHEMA_PAGE_SIZE_DESC = "Maximum number of records per page";

  /** Example value for the page size. */
  public static final String SCHEMA_PAGE_SIZE_EXAMPLE = "20";

  /** Description for the total number of elements matching the query criteria. */
  public static final String SCHEMA_TOTAL_ELEMENTS_DESC = "Total number of matching elements across all pages";

  /** Example value for the total number of matching records. */
  public static final String SCHEMA_TOTAL_ELEMENTS_EXAMPLE = "150";

  /** Description for the total number of available pages. */
  public static final String SCHEMA_TOTAL_PAGES_DESC = "Total number of available pages";

  /** Example value for the total number of pages. */
  public static final String SCHEMA_TOTAL_PAGES_EXAMPLE = "8";

  /** Description for the flag indicating whether a subsequent page exists. */
  public static final String SCHEMA_HAS_NEXT_DESC = "Indicates whether a subsequent page exists";

  /** Example value for the hasNext flag. */
  public static final String SCHEMA_HAS_NEXT_EXAMPLE = "true";

  /** Description for the UUIDv7 cursor of the last item used for O(1) Keyset Pagination. */
  public static final String SCHEMA_NEXT_CURSOR_DESC =
      "UUIDv7 cursor of the last item for O(1) Keyset Pagination";

  /** Security scheme identifier for JWT Bearer token authentication in Swagger UI. */
  public static final String SECURITY_SCHEME_BEARER = "BearerAuth";

  /** HTTP authentication scheme name for Bearer tokens. */
  public static final String SECURITY_SCHEME_TYPE_BEARER = "bearer";

  /** Bearer token format descriptor for Swagger UI. */
  public static final String SECURITY_SCHEME_FORMAT_JWT = "JWT";

  /** Suffix appended to dynamic controller tags in OpenAPI documentation. */
  public static final String TAG_DYNAMIC_SUFFIX = " (Dynamic Auto-API)";

  /** HTTP 200 status code key in OpenAPI responses. */
  public static final String RESPONSE_200_CODE = "200";

  /** Default description for HTTP 200 responses in OpenAPI. */
  public static final String RESPONSE_200_DESC = "Successful execution";

  /** JSON media type identifier for OpenAPI request/response bodies. */
  public static final String MEDIA_TYPE_JSON = "application/json";

  /** OpenAPI parameter location for URL path variables. */
  public static final String PARAM_IN_PATH = "path";

  /** OpenAPI parameter location for URL query parameters. */
  public static final String PARAM_IN_QUERY = "query";

  /** OpenAPI primitive string schema type. */
  public static final String SCHEMA_TYPE_STRING = "string";

  /** OpenAPI object schema type. */
  public static final String SCHEMA_TYPE_OBJECT = "object";

  /** Opening parenthesis prefix for operation summary formatting. */
  public static final String SUMMARY_OPEN_PAREN = " (";

  /** Closing parenthesis suffix for operation summary formatting. */
  public static final String SUMMARY_CLOSE_PAREN = ")";

  /** Space character used in tag sanitization. */
  public static final String SPACE_TOKEN = " ";

  /** Underscore separator for OpenAPI operation identifiers. */
  public static final String UNDERSCORE_TOKEN = "_";

  /** Opening brace delimiter for URI path parameter placeholders. */
  public static final char PATH_VAR_OPEN_BRACE = '{';

  /** Closing brace delimiter for URI path parameter placeholders. */
  public static final char PATH_VAR_CLOSE_BRACE = '}';

  /** Initial capacity for the dynamic OpenAPI paths map. */
  public static final int DYNAMIC_PATHS_INITIAL_CAPACITY = 512;

  /** Concurrent registry of dynamically synthesized OpenAPI PathItem definitions. */
  public static final Map<String, PathItem> DYNAMIC_OPENAPI_PATHS =
      new ConcurrentHashMap<>(DYNAMIC_PATHS_INITIAL_CAPACITY);

  /** HTTP 201 status code key in OpenAPI responses. */
  public static final String RESPONSE_201_CODE = "201";

  /** Default description for HTTP 201 responses in OpenAPI. */
  public static final String RESPONSE_201_DESC = "Resource created successfully";

  /** HTTP 400 status code key in OpenAPI responses. */
  public static final String RESPONSE_400_CODE = "400";

  /** HTTP 401 status code key in OpenAPI responses. */
  public static final String RESPONSE_401_CODE = "401";

  /** HTTP 403 status code key in OpenAPI responses. */
  public static final String RESPONSE_403_CODE = "403";

  /** HTTP 404 status code key in OpenAPI responses. */
  public static final String RESPONSE_404_CODE = "404";

  /** HTTP 500 status code key in OpenAPI responses. */
  public static final String RESPONSE_500_CODE = "500";

  /** Default description for HTTP 400 responses in OpenAPI. */
  public static final String RESPONSE_400_DESC = "Bad request or invalid parameters";

  /** Default description for HTTP 401 responses in OpenAPI. */
  public static final String RESPONSE_401_DESC = "Unauthorized or invalid JWT token";

  /** Default description for HTTP 403 responses in OpenAPI. */
  public static final String RESPONSE_403_DESC = "Forbidden due to insufficient permissions";

  /** Default description for HTTP 404 responses in OpenAPI. */
  public static final String RESPONSE_404_DESC = "Requested resource not found";

  /** Default description for HTTP 500 responses in OpenAPI. */
  public static final String RESPONSE_500_DESC = "Unexpected internal server error";

  /** OpenAPI tag name for authentication controller endpoints. */
  public static final String TAG_AUTH = "Authentication";

  /** OpenAPI tag description for authentication controller endpoints. */
  public static final String TAG_AUTH_DESC =
      "Stateless JWT bearer token generation for client applications, Swagger UI, and Live Studio";

  /** OpenAPI summary for JWT token generation endpoint. */
  public static final String OP_AUTH_TOKEN_SUMMARY = "Generate Stateless JWT Bearer Token";

  /** OpenAPI description for JWT token generation endpoint. */
  public static final String OP_AUTH_TOKEN_DESC =
      "Issues a signed HMAC JWT bearer token with specified username and RBAC role";

  /** OpenAPI description for JWT token parameter username. */
  public static final String PARAM_AUTH_USERNAME_DESC = "Target authenticated username identity";

  /** OpenAPI description for JWT token parameter role. */
  public static final String PARAM_AUTH_ROLE_DESC = "Target RBAC authority role name";

  /** OpenAPI summary for circuit breaker telemetry endpoint. */
  public static final String OP_CB_SUMMARY = "Inspect Circuit Breakers Telemetry";

  /** OpenAPI description for circuit breaker telemetry endpoint. */
  public static final String OP_CB_DESC =
      "Returns current state (CLOSED, OPEN, HALF_OPEN), failure rates, and counters for entity circuit breakers";

  /** OpenAPI tag name for multi-database health telemetry. */
  public static final String TAG_DB_CLUSTER = "Database Cluster Telemetry";

  /** OpenAPI tag description for multi-database health telemetry. */
  public static final String TAG_DB_CLUSTER_DESC =
      "Endpoints for inspecting multi-platform database cluster connectivity and replication state";

  /** OpenAPI summary for multi-database cluster health endpoint. */
  public static final String OP_DB_HEALTH_SUMMARY = "Check Multi-Platform Database Cluster Health";

  /** OpenAPI description for multi-database cluster health endpoint. */
  public static final String OP_DB_HEALTH_DESC =
      "Pings primary and replica nodes across registered database platforms to verify latency and failover readiness";

  /** OpenAPI tag name for W3C TraceContext system observability. */
  public static final String TAG_OBSERVABILITY = "System Observability";

  /** OpenAPI tag description for W3C TraceContext system observability. */
  public static final String TAG_OBSERVABILITY_DESC =
      "Endpoints for inspecting distributed tracing metadata and telemetry context";

  /** OpenAPI summary for W3C TraceContext endpoint. */
  public static final String OP_TRACE_CTX_SUMMARY = "Get Active W3C TraceContext";

  /** OpenAPI description for W3C TraceContext endpoint. */
  public static final String OP_TRACE_CTX_DESC =
      "Returns active traceId, spanId, and parentSpanId propagated via W3C traceparent";

  /** OpenAPI tag name for GraphQL dynamic engine endpoints. */
  public static final String TAG_GRAPHQL = "Dynamic GraphQL Engine";

  /** OpenAPI tag description for GraphQL dynamic engine endpoints. */
  public static final String TAG_GRAPHQL_DESC =
      "Endpoints for introspection and unified query execution across auto-generated GraphQL schemas";

  /** OpenAPI summary for GraphQL SDL schema endpoint. */
  public static final String OP_GRAPHQL_SCHEMA_SUMMARY = "Get Auto-Generated GraphQL SDL Schema";

  /** OpenAPI description for GraphQL SDL schema endpoint. */
  public static final String OP_GRAPHQL_SCHEMA_DESC =
      "Generates and exports the complete GraphQL Schema Definition Language (SDL) for all discovered entities";

  /** OpenAPI summary for GraphQL execution endpoint. */
  public static final String OP_GRAPHQL_EXEC_SUMMARY = "Execute Dynamic GraphQL Query";

  /** Regex matching non-alphanumeric characters when sanitizing OpenAPI operation identifiers. */
  public static final String REGEX_NON_ALPHANUMERIC = "[^A-Za-z0-9_]";

  /** OpenAPI description for GraphQL execution endpoint. */
  public static final String OP_GRAPHQL_EXEC_DESC =
      "Executes structured read-only GraphQL queries (get*, list*, count*) against the in-memory compiled schema (mutations disabled by default)";

  /** Thread-safe set of entity classes exposed via dynamic controllers for schema synthesis. */
  public static final java.util.Set<Class<?>> REGISTERED_SCHEMA_ENTITIES =
      java.util.concurrent.ConcurrentHashMap.newKeySet();

  /** Schema description suffix added for {@code @FieldSecurity}-restricted fields. */
  public static final String SCHEMA_FIELD_SECURITY_MASKED_NOTE =
      " [Masked by @FieldSecurity unless caller holds required role]";

  /** OpenAPI extension flag marking protected entity attributes in schemas. */
  public static final String EXT_FIELD_SECURITY_MASKED = "x-field-security-masked";

  /** OpenAPI schema type identifier for boolean attributes. */
  public static final String TYPE_BOOLEAN = "boolean";

  /** OpenAPI schema type identifier for integer attributes. */
  public static final String TYPE_INTEGER = "integer";

  /** OpenAPI schema type identifier for numeric attributes. */
  public static final String TYPE_NUMBER = "number";

  /** OpenAPI schema type identifier for array attributes. */
  public static final String TYPE_ARRAY = "array";

  /** OpenAPI schema type identifier for object definitions. */
  public static final String TYPE_OBJECT = "object";

  /** OpenAPI schema type identifier for string attributes. */
  public static final String TYPE_STRING = "string";

  /** OpenAPI schema format identifier for UUID fields. */
  public static final String FORMAT_UUID = "uuid";

  /** OpenAPI schema format identifier for ISO-8601 date fields. */
  public static final String FORMAT_DATE = "date";

  /** OpenAPI schema format identifier for ISO-8601 date-time fields. */
  public static final String FORMAT_DATE_TIME = "date-time";
}
