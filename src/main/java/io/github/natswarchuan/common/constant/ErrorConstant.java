package io.github.natswarchuan.common.constant;

/**
 * Set of constants that identify business error codes and multilingual message keys (i18n).
 * @author NatswarChuan
 */
public final class ErrorConstant {

  private ErrorConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Error code when entity resource not found by ID. */
  public static final String ERR_RESOURCE_NOT_FOUND = "error.resource.not.found";

  /** Error code when input parameter or filter syntax is invalid. */
  public static final String ERR_INVALID_PARAMETER = "error.parameter.invalid";

  /** Error code when data is duplicated or has a constraint conflict. */
  public static final String ERR_CONFLICT = "error.resource.conflict";

  /** Error code for business rule violation or invalid State Machine state transition. */
  public static final String ERR_BUSINESS_RULE_VIOLATION = "error.business.rule.violation";

  /** Default message when a business rule is violated. */
  public static final String MSG_BUSINESS_RULE_VIOLATION = "Business rule or state transition violation";

  /** Default message when duplicate unique business key. */
  public static final String MSG_DUPLICATE_UNIQUE_FIELD = "Duplicate value detected for unique business field";

  /** Error code when the corresponding entity for Controller Proxy cannot be determined. */
  public static final String ERR_ENTITY_RESOLUTION = "error.proxy.entity.resolution";

  /** Error code when method execution on Java Dynamic Proxy failed. */
  public static final String ERR_PROXY_INVOCATION = "error.proxy.invocation";

  /** Error code when input validation (@Valid) fails. */
  public static final String ERR_VALIDATION_FAILED = "error.validation.failed";

  /** Error code when request has not been authenticated (401). */
  public static final String ERR_UNAUTHORIZED = "error.security.unauthorized";

  /** Error code when resource access is not authorized (403). */
  public static final String ERR_FORBIDDEN = "error.security.forbidden";

  /** Error code when HTTP method is not supported (405). */
  public static final String ERR_METHOD_NOT_ALLOWED = "error.http.method.not.allowed";

  /** Default message when HTTP method is not supported (405). */
  public static final String MSG_METHOD_NOT_ALLOWED = "Request HTTP method not supported for this endpoint";

  /** Error code when HTTP media type is unsupported (415). */
  public static final String ERR_UNSUPPORTED_MEDIA_TYPE = "error.http.media.type.unsupported";

  /** Error code when client request rate limit is exceeded (429). */
  public static final String ERR_TOO_MANY_REQUESTS = "error.security.rate.limited";

  /** Error code when service or dependency is unavailable (503). */
  public static final String ERR_SERVICE_UNAVAILABLE = "error.service.circuit.breaker.open";

  /** Default message when HTTP media type is unsupported (415). */
  public static final String MSG_UNSUPPORTED_MEDIA_TYPE = "Content-Type media type not supported";

  /** Error code when request body JSON is malformed or unreadable (400). */
  public static final String ERR_MALFORMED_JSON = "error.http.json.malformed";

  /** Default message when request body JSON is malformed (400). */
  public static final String MSG_MALFORMED_JSON = "Malformed or unreadable JSON request body";

  /** Error code when packet size exceeds limit (413). */
  public static final String ERR_PAYLOAD_TOO_LARGE = "error.http.payload.too.large";

  /** Default message when request payload exceeds configured size limit (413). */
  public static final String MSG_PAYLOAD_TOO_LARGE = "Request payload exceeds maximum allowed size";

  public static final String ERR_HEADER_TOO_LARGE = "error.http.header.too.large";

  /** Error code when concurrency contention or lock conflict occurs (409). */
  public static final String ERR_CONCURRENCY_CONFLICT = "error.concurrency.conflict";

  /** Default message when optimistic or pessimistic locking conflict occurs. */
  public static final String MSG_CONCURRENCY_CONFLICT = "Concurrent modification detected. Please refresh and retry";

  /** Error code when database integrity or foreign key constraint is violated (409). */
  public static final String ERR_DATA_INTEGRITY_VIOLATION = "error.data.integrity.violation";

  /** Default message when data integrity constraint is violated. */
  public static final String MSG_DATA_INTEGRITY_VIOLATION = "Data integrity or unique constraint violation occurred";

  /** Error code when circuit breaker is open or downstream service unavailable (503). */
  public static final String ERR_CIRCUIT_BREAKER_OPEN = "error.service.circuit.breaker.open";

  /** Default message when circuit breaker rejects call. */
  public static final String MSG_CIRCUIT_BREAKER_OPEN = "Downstream service degraded; circuit breaker is open";

  /** Error code when an in-flight idempotent request is currently processing (409). */
  public static final String ERR_CONCURRENT_IDEMPOTENT_IN_FLIGHT = "error.idempotency.in.flight";

  /** Default message when identical idempotent request is in-flight. */
  public static final String MSG_CONCURRENT_IDEMPOTENT_IN_FLIGHT = "Identical idempotent request is currently processing";

  /** Error code for batch chunk processing validation failure. */
  public static final String ERR_BATCH_VALIDATION = "error.batch.validation";

  /** Default message for batch chunk processing validation failure. */
  public static final String MSG_BATCH_VALIDATION = "Validation error encountered during batch execution";

  /** Error code when dynamic query parameters contain dangerous injection patterns (400). */
  public static final String ERR_MALICIOUS_QUERY_DETECTED = "error.security.malicious.query";

  /** Default message when malicious query pattern is detected. */
  public static final String MSG_MALICIOUS_QUERY_DETECTED = "Potentially malicious or invalid characters detected in query";

  /** Unexpected internal system error code (500). */
  public static final String ERR_INTERNAL_SERVER = "error.internal.server";

  /** Error code when sub-resource relationship or path segment is not found (404). */
  public static final String ERR_SUB_RESOURCE_NOT_FOUND = "error.subresource.not.found";

  /** Error code when cyclic or recurring resource traversal is detected in sub-resource path (422). */
  public static final String ERR_CYCLIC_SUB_RESOURCE_DETECTED = "error.subresource.cyclic.detected";

  /** Default message when data validation fails. */
  public static final String MSG_VALIDATION_FAILED = "Input validation failed";

  /** Default message when internal system error occurs. */
  public static final String MSG_INTERNAL_SERVER = "An unexpected internal server error occurred";

  /** message default when resource not found. */
  public static final String MSG_RESOURCE_NOT_FOUND = "Requested resource was not found";

  /** message default when invalid parameter. */
  public static final String MSG_INVALID_PARAMETER = "Invalid request parameter provided";

  /** Stack frame class prefix identifying JDK dynamic proxy synthetic frames to redact. */
  public static final String FRAME_PREFIX_JDK_PROXY = "jdk.proxy";

  /** Stack frame class prefix identifying legacy Sun dynamic proxy frames to redact. */
  public static final String FRAME_PREFIX_COM_SUN_PROXY = "com.sun.proxy";

  /** Stack frame class prefix identifying framework dynamic proxy internals to redact. */
  public static final String FRAME_PREFIX_CONTROLLER_PROXY = "io.github.natswarchuan.core.proxy.";

  /** Stack frame token identifying Spring CGLIB generated proxy frames to redact. */
  public static final String FRAME_TOKEN_CGLIB = "$$SpringCGLIB$$";

  /** Stack frame class prefix identifying internal JDK reflection invocation frames. */
  public static final String FRAME_PREFIX_REFLECT = "jdk.internal.reflect.";

  /** Maximum recursive unwrapping depth for nested reflective invocation wrapper exceptions. */
  public static final int MAX_CAUSE_UNWRAP_DEPTH = 10;

  /** Diagnostic format delimiter joining sanitized stack trace summary lines. */
  public static final String STACK_FRAME_SEPARATOR = "\n\tat ";
}

