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
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class OpenApiConstant {

  private OpenApiConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Application title displayed in OpenAPI documentation. */
  public static final String API_TITLE = "Controller-To-API Dynamic Proxy Enterprise Framework";

  /** Specification version of the OpenAPI documentation. */
  public static final String API_VERSION = "0.0.1";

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
  public static final String SCHEMA_TIMESTAMP_DESC = "Response generation timestamp in ISO-8601 UTC";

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
}
