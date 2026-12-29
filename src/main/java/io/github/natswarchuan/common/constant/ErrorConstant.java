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
  public static final String ERR_SERVICE_UNAVAILABLE = "error.service.unavailable";

  /** Default message when service or dependency is unavailable (503). */
  public static final String MSG_SERVICE_UNAVAILABLE =
      "Service or backing dependency is temporarily unavailable";

  /** Error code when HTTP method is not allowed for a storage presigned request (400). */
  public static final String ERR_STORAGE_METHOD_NOT_ALLOWED =
      "error.storage.method_not_allowed";

  /** Error code when storage configuration is invalid or incomplete (400). */
  public static final String ERR_STORAGE_CONFIG_INVALID = "error.storage.config.invalid";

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

  /** Maximum cause-chain depth inspected by the startup failure analyzer. */
  public static final int MAX_FAILURE_ANALYZER_DEPTH = 16;

  /** Diagnostic token matching missing JWT_SECRET placeholder errors at startup. */
  public static final String TOKEN_JWT_SECRET_PLACEHOLDER = "Could not resolve placeholder 'JWT_SECRET'";

  /** Diagnostic token matching missing DB_PRIMARY_URL placeholder errors at startup. */
  public static final String TOKEN_DB_PRIMARY_URL_PLACEHOLDER =
      "Could not resolve placeholder 'DB_PRIMARY_URL'";

  /** Diagnostic token matching CGLIB final-class AOP proxy creation failures. */
  public static final String TOKEN_CGLIB_FINAL_CLASS = "Cannot subclass final class";

  /** FailureAnalysis description prefix for InvalidConfigurationException errors. */
  public static final String MSG_INVALID_CONFIG_ANALYZER =
      "Spring-NWVMC configuration validation failed: ";

  /** FailureAnalysis remediation guidance for InvalidConfigurationException errors. */
  public static final String ACTION_INVALID_CONFIG_ANALYZER =
      "Review the reported annotation or application.yml property and restart the application.";

  /** FailureAnalysis description for missing JWT_SECRET environment variable. */
  public static final String DESC_MISSING_JWT_SECRET =
      "Mandatory environment variable 'JWT_SECRET' is not set for the active Spring profile.";

  /** FailureAnalysis remediation for missing JWT_SECRET environment variable. */
  public static final String ACTION_MISSING_JWT_SECRET =
      "Run with \"-Dspring-boot.run.profiles=dev\" for local development, or set JWT_SECRET (>= 32 bytes / 256-bit Base64) for production.";

  /** FailureAnalysis description for missing DB_PRIMARY_URL environment variable. */
  public static final String DESC_MISSING_DB_PRIMARY_URL =
      "Mandatory environment variable 'DB_PRIMARY_URL' is not set for the active Spring profile.";

  /** FailureAnalysis remediation for missing DB_PRIMARY_URL environment variable. */
  public static final String ACTION_MISSING_DB_PRIMARY_URL =
      "Run with \"-Dspring-boot.run.profiles=dev\" for H2 in-memory defaults, or export DB_PRIMARY_URL, DB_USERNAME, and DB_PASSWORD.";

  /** FailureAnalysis description prefix for CGLIB final-class AOP failures. */
  public static final String DESC_CGLIB_FINAL_CLASS =
      "Spring AOP could not proxy a final bean class: ";

  /** FailureAnalysis remediation for CGLIB final-class AOP failures. */
  public static final String ACTION_CGLIB_FINAL_CLASS =
      "Remove the 'final' modifier from the annotated @Service class and any method carrying @AutoCacheable, @DistributedLock, @Idempotent, or @TargetDataSource.";

  /** Error code emitted when duplicate idempotent invocation conflicts (HTTP 409). */
  public static final String ERR_IDEMPOTENCY_CONFLICT = "error.idempotency.conflict";

  /** Class-name token identifying Spring {@code ResponseStatusException} for status mapping. */
  public static final String STR_RESPONSE_STATUS_EXCEPTION = "ResponseStatusException";

  /** Reflective getter name for {@code ResponseStatusException#getStatusCode()}. */
  public static final String METHOD_GET_STATUS_CODE = "getStatusCode";

  /** Reflective getter name for {@code ResponseStatusException#getReason()}. */
  public static final String METHOD_GET_REASON = "getReason";

  /** Reflective getter name for Spring {@code HttpStatusCode#value()}. */
  public static final String METHOD_VALUE = "value";

  /** Configuration error code when {@code @StateMachine} transition syntax is malformed. */
  public static final String ERR_STATE_MACHINE_CONFIG = "error.configuration.invalid";

  /** Semantic alias for configuration/AOP-proxyability validation errors. */
  public static final String ERR_INVALID_CONFIGURATION = ERR_STATE_MACHINE_CONFIG;

  /** Remediation message when a {@code @StateMachine} transition rule omits colon or targets. */
  public static final String MSG_STATE_MACHINE_INVALID_RULE =
      "Fail-Fast Configuration Error: @StateMachine on '%s.%s' has malformed transition rule '%s'. Expected 'FROM:TO1,TO2'.";

  /** Remediation message when an {@code @AutoRestController} entity lacks a UUID {@code id} PK. */
  public static final String MSG_ENTITY_PRIMARY_KEY_TYPE =
      "Fail-Fast Entity Error: @AutoRestController entity '%s' must declare a UUID primary key field named 'id' annotated with @Id.";

  /** Warning log when an entity does not extend {@code BaseAuditEntity}. */
  public static final String MSG_ENTITY_NON_AUDIT_WARN =
      "Entity [{}] does not extend BaseAuditEntity; soft-delete, optimistic locking (@Version), and audit timestamps will be skipped.";

  /** Warning log emitted when zero {@code @AutoRestController} interfaces are discovered. */
  public static final String MSG_ZERO_AUTO_CONTROLLERS =
      "Spring-NWVMC discovered 0 @AutoRestController interfaces in packages {}. Confirm your controller interface is inside the @SpringBootApplication package tree and annotated with @AutoRestController.";

  /** Error message when strict {@code -parameters} fail-fast mode detects synthetic arg names. */
  public static final String MSG_PARAMETERS_FLAG_FAIL_FAST =
      "Fail-Fast Compilation Error: Missing javac '-parameters' flag (detected synthetic parameter name '%s'). Add <parameters>true</parameters> to maven-compiler-plugin.";

  /** Error message when an AOP-annotated host bean class or method is declared {@code final}. */
  public static final String MSG_FINAL_AOP_TARGET_UNSUPPORTED =
      "Fail-Fast AOP Error: Bean '%s' uses Spring-NWVMC proxy annotations but declares 'final' on %s. Remove 'final' so CGLIB proxies can weave advice.";

  /** Remediation hint appended to {@code EntityResolutionException} when metamodel is empty. */
  public static final String MSG_EMPTY_ENTITY_METAMODEL_HINT =
      " (JPA metamodel is empty — verify @EntityScan / spring.jpa entity packages include your @Entity classes)";

  /** Class name probed on classpath to detect optional Springdoc Swagger UI presence. */
  public static final String CLASS_SPRINGDOC_SWAGGER_UI =
      "org.springdoc.core.properties.SwaggerUiConfigProperties";

  /** Spring {@code ComponentScan} annotation FQCN used when merging host scan packages. */
  public static final String CLASS_COMPONENT_SCAN =
      "org.springframework.context.annotation.ComponentScan";

  /** Package-query hint when resolving {@code EntityScanPackages#get(BeanFactory)}. */
  public static final String METHOD_GET_PACKAGE_NAMES = "getPackageNames";

  /** Error code suffix key prefix when synthesizing generic {@code ResponseStatusException} bodies. */
  public static final String ERR_HTTP_STATUS_PREFIX = "error.http.status.";

  /** Regex capturing Spring Boot unresolved property placeholder tokens strictly. */
  public static final String REGEX_UNRESOLVED_PLACEHOLDER =
      "Could not resolve placeholder '([^']+)'";

  /** Precompiled pattern matching Spring Boot unresolved placeholder exception messages. */
  public static final java.util.regex.Pattern PATTERN_UNRESOLVED_PLACEHOLDER =
      java.util.regex.Pattern.compile(REGEX_UNRESOLVED_PLACEHOLDER);

  /** Token-to-diagnosis lookup map powering {@code StartupFailureAnalysisUtil}. */
  public static final java.util.Map<String, String[]> FAILURE_ANALYZER_HINTS =
      java.util.Map.of(
          "JWT_SECRET",
          new String[] {DESC_MISSING_JWT_SECRET, ACTION_MISSING_JWT_SECRET},
          "DB_PRIMARY_URL",
          new String[] {DESC_MISSING_DB_PRIMARY_URL, ACTION_MISSING_DB_PRIMARY_URL},
          "DB_USERNAME",
          new String[] {
            "Missing DB_USERNAME environment variable placeholder.",
            "Export DB_USERNAME or run with \"-Dspring-boot.run.profiles=dev\"."
          },
          "DB_PASSWORD",
          new String[] {
            "Missing DB_PASSWORD environment variable placeholder.",
            "Export DB_PASSWORD or run with \"-Dspring-boot.run.profiles=dev\"."
          },
          "DB_REPLICA_URL",
          new String[] {
            "Missing DB_REPLICA_URL environment variable placeholder.",
            "Export DB_REPLICA_URL or disable replica routing in application.yml."
          },
          "BeanCurrentlyInCreationException",
          new String[] {
            "Circular Spring bean dependency detected during startup.",
            "Break the cycle using ObjectProvider<T>, @Lazy injection, a stateless *Util class, or events."
          },
          "EntityResolutionException",
          new String[] {
            "Unable to resolve managed JPA entity during startup.",
            "Verify @EntityScan includes your @Entity packages (extend BaseAuditEntity if using soft-delete or auditing)."
          });
}

