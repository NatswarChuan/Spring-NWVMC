package io.github.natswarchuan.common.constant;

/**
 * Standardized constants for SLF4J log messages, operation names, and telemetry format strings.
 *
 * <p>Guarantees zero raw string literals within {@code log.info}, {@code log.debug},
 * {@code log.warn}, and {@code log.error} invocations.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class LogConstant {

  private LogConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Log message format string for starting method execution without parameters. */
  public static final String START_METHOD = "Starting execution of {}";

  /** Log message format string for finishing method execution without parameters. */
  public static final String FINISH_METHOD = "Finished execution of {}";

  /** Log message format string for starting method execution with a parameter. */
  public static final String START_METHOD_WITH_PARAM = "Starting {} with parameter={}";

  /** Log message format string for finishing method execution with a result. */
  public static final String FINISH_METHOD_WITH_RESULT = "Finished {} with result={}";

  /** Log message format string for starting an entity operation with parameters. */
  public static final String START_ENTITY_OPERATION = "Starting {} for entity={} with param={}";

  /** Log message format string for successfully finishing an entity operation. */
  public static final String FINISH_ENTITY_OPERATION = "Finished {} for entity={} successfully";

  /** Log message format string when discovering and registering a Java Dynamic Proxy controller bean. */
  public static final String REGISTER_PROXY_CONTROLLER =
      "Registered Dynamic Proxy Controller bean={} mapped to entity={} at path={}";

  /** Log message format string when dynamically binding a RESTful endpoint to Spring RequestMappingHandlerMapping. */
  public static final String MAPPED_AUTO_ENDPOINT =
      "Auto-registered REST endpoint: [{} {}] -> controller={}#{}";

  /** Log warning message when serializing an entity record to JSON Lines format fails. */
  public static final String LOG_WARN_SERIALIZE_RECORD =
      "Failed to serialize entity record to JSON Line: message={}";

  /** Log warning message when catching a business exception. */
  public static final String LOG_WARN_BUSINESS =
      "Business exception occurred: status={}, errorCode={}, message={}";

  /** Log warning message when input validation fails. */
  public static final String LOG_VALIDATION_ERROR =
      "Validation error occurred: message={}";

  /** Log error message when an unexpected system exception is caught. */
  public static final String LOG_UNEXPECTED_EXCEPTION =
      "Unexpected system exception occurred: {}";

  /** Log error message when an unhandled exception occurs within the servlet filter chain. */
  public static final String LOG_FILTER_EXCEPTION =
      "Exception caught in ServletFilterExceptionHandler: {}";

  /** Operation name for converting a filter value to Comparable. */
  public static final String OP_CONVERT_TO_COMPARABLE = "convertToComparable";

  /** Operation name for building JPA criteria predicates. */
  public static final String OP_BUILD_ALL_PREDICATES = "buildAllPredicates";

  /** Operation name for executing numeric aggregation queries. */
  public static final String OP_EXECUTE_NUMERIC_AGGREGATION = "executeNumericAggregation";

  /** Operation name for executing offset-based paginated queries. */
  public static final String OP_EXECUTE_PAGED_QUERY = "executePagedQuery";

  /** Operation name for executing keyset-based cursor paginated queries. */
  public static final String OP_EXECUTE_KEYSET_QUERY = "executeKeysetQuery";

  /** Operation name for parsing URL query parameters. */
  public static final String OP_PARSE_QUERY_REQUEST = "parseQueryRequest";

  /** Operation name for resolving an entity class by name. */
  public static final String OP_RESOLVE_ENTITY_CLASS = "resolveEntityClassByName";

  /** Operation name for introspecting and extracting entity metadata. */
  public static final String OP_EXTRACT_ENTITY_METADATA = "extractEntityMetadata";

  /** Operation name for scanning and registering proxy controllers. */
  public static final String OP_SCAN_PROXY_CONTROLLERS = "scanAndRegisterAllProxyControllers";

  /** Operation name for finding an offset page on the service layer. */
  public static final String OP_FIND_PAGE = "findPage";

  /** Operation name for finding a keyset page on the service layer. */
  public static final String OP_FIND_KEYSET_PAGE = "findKeysetPage";

  /** Operation name for finding all matching records on the service layer. */
  public static final String OP_FIND_ALL_MATCHING = "findAllMatching";

  /** Operation name for counting matching records on the service layer. */
  public static final String OP_COUNT_MATCHING = "countMatching";

  /** Operation name for verifying matching records existence on the service layer. */
  public static final String OP_EXISTS_MATCHING = "existsMatching";

  /** Operation name for computing numeric aggregates on the service layer. */
  public static final String OP_AGGREGATE_NUMERIC = "aggregateNumericField";

  /** Operation name for finding distinct field values on the service layer. */
  public static final String OP_FIND_DISTINCT = "findDistinctValues";

  /** Operation name for finding top-ranked records on the service layer. */
  public static final String OP_FIND_TOP = "findTopRecords";

  /** Operation name for finding an entity by primary key identifier on the service layer. */
  public static final String OP_FIND_BY_ID = "findById";

  /** Operation name for creating an entity on the service layer. */
  public static final String OP_CREATE = "create";

  /** Operation name for creating entities in batch on the service layer. */
  public static final String OP_CREATE_BATCH = "createBatch";

  /** Operation name for upserting an entity on the service layer. */
  public static final String OP_UPSERT = "upsert";

  /** Operation name for upserting entities in batch on the service layer. */
  public static final String OP_UPSERT_BATCH = "upsertBatch";

  /** Operation name for updating an entity on the service layer. */
  public static final String OP_UPDATE = "update";

  /** Operation name for deleting an entity by identifier on the service layer. */
  public static final String OP_DELETE_BY_ID = "deleteById";

  /** Operation name for deleting entities in batch on the service layer. */
  public static final String OP_DELETE_BATCH = "deleteBatch";

  /** Operation name for restoring a soft-deleted entity by identifier on the service layer. */
  public static final String OP_RESTORE_BY_ID = "restoreById";

  /** Operation name for executing derived query methods on the service layer. */
  public static final String OP_EXECUTE_DERIVED_QUERY = "executeDerivedQuery";

  /** Operation name for executing state machine transitions on the service layer. */
  public static final String OP_TRANSITION_STATE = "transitionState";

  /** Operation name for atomically adjusting a numeric field on the service layer. */
  public static final String OP_ADJUST_NUMERIC_FIELD = "adjustNumericField";

  /** Operation name for performing batch updates matching dynamic filter criteria on the service layer. */
  public static final String OP_UPDATE_BATCH_BY_FILTER = "updateBatchByFilter";

  /** Operation name for cloning an entity on the service layer. */
  public static final String OP_CLONE_ENTITY = "cloneEntity";

  /** Operation name for executing grouped aggregation analytics on the service layer. */
  public static final String OP_GROUP_BY_ANALYTICS = "groupByAnalytics";

  /** Operation name for exporting records to CSV format on the service layer. */
  public static final String OP_EXPORT_CSV = "exportCsv";

  /** Operation name for exporting records to JSON Lines format on the service layer. */
  public static final String OP_EXPORT_JSONL = "exportJsonl";

  /** Operation name for importing records from CSV format on the service layer. */
  public static final String OP_IMPORT_CSV = "importCsv";

  /** Operation name for importing records from JSON Lines format on the service layer. */
  public static final String OP_IMPORT_JSONL = "importJsonl";

  /** Operation name for applying RFC 6902 JSON Patch modifications on the service layer. */
  public static final String OP_PATCH_RFC6902 = "patchRfc6902";

  /** Operation name for comparing entity diffs on the service layer. */
  public static final String OP_COMPARE_ENTITY_DIFF = "compareEntityDiff";

  /** Operation name for retrieving entity metadata on the service layer. */
  public static final String OP_GET_ENTITY_METADATA = "getEntityMetadata";

  /** Operation name for executing business action annotations on the service layer. */
  public static final String OP_EXECUTE_BUSINESS_ACTION = "executeBusinessAction";

  /** Log warning format string when a client exceeds rate limit quotas. */
  public static final String LOG_WARN_RATE_LIMIT =
      "Rate limit exceeded for clientIp={}, requestUri={}";

  /** Log warning format string when concurrency contention or lock conflict occurs. */
  public static final String LOG_CONCURRENCY_CONFLICT =
      "Concurrency conflict or lock acquisition failure: status={}, message={}";

  /** Log warning format string when data integrity or unique database constraints are violated. */
  public static final String LOG_DATA_INTEGRITY_VIOLATION =
      "Data integrity or database constraint violation: status={}, message={}";

  /** Log warning format string when a circuit breaker trips and rejects an outbound call. */
  public static final String LOG_CIRCUIT_BREAKER_OPEN =
      "Circuit breaker open call rejected: status={}, message={}";

  /** Log warning format string when an inbound payload exceeds maximum allowable size. */
  public static final String LOG_PAYLOAD_TOO_LARGE =
      "Request payload exceeds max upload limit: status={}, message={}";

  /** Log warning format string when suspicious or malicious query patterns are detected. */
  public static final String LOG_MALICIOUS_QUERY =
      "Malicious query pattern detected: parameter={}, value={}";

  /** Operation name for authenticating JWT tokens in security filters. */
  public static final String OP_AUTHENTICATE_JWT = "authenticateJwt";

  /** Operation name for generating JWT tokens in security providers. */
  public static final String OP_GENERATE_JWT = "generateJwt";

  /** Operation name for evaluating access control policies in security components. */
  public static final String OP_EVALUATE_SECURITY = "evaluateSecurity";

  /** Log warning format string when an authenticated user is denied access to an entity operation. */
  public static final String LOG_WARN_ACCESS_DENIED =
      "Access denied for user={}, entity={}, operation={}, requiredRoles={}";

  /** Log warning format string when an unauthenticated request attempts accessing secured entities. */
  public static final String LOG_WARN_UNAUTHENTICATED =
      "Unauthenticated request for secured entity={}, operation={}";

  /** Operation name for navigating arbitrary-depth nested sub-resources. */
  public static final String OP_NAVIGATE_SUB_RESOURCES = "navigateSubResources";

  /** Log warning format string when cyclic or recursive sub-resource traversal is rejected. */
  public static final String LOG_WARN_CYCLIC_SUB_RESOURCE =
      "Cyclic sub-resource navigation detected and rejected: resource={}, fullPath={}";

  /** Log operation identifier for dynamic sparse projection. */
  public static final String OP_APPLY_PROJECTION = "applyProjection";

  /** Log operation identifier for multi-tenant ownership verification. */
  public static final String OP_ASSERT_TENANT_OWNERSHIP = "assertTenantOwnership";

  /** Log warning emitted when host ApplicationContext exposure policy resolution falls back. */
  public static final String LOG_WARN_EXPOSURE_POLICY_FALLBACK =
      "Unable to resolve ApplicationContext exposure policy; falling back to defaults: {}";

  /** Log operation identifier for detached snapshot cloning. */
  public static final String OP_CLONE_SNAPSHOT = "createDetachedShallowCopy";

  /** Log operation identifier for GraphQL tenant/RLS security enforcement. */
  public static final String OP_GRAPHQL_SECURITY = "enforceGraphQlSecurity";

  /** Log operation identifier for multi-tenant query scoping and injection. */
  public static final String OP_TENANT_SECURITY = "tenantSecurityFilter";

  /** Log operation identifier for capturing and binding proxy ThreadLocal state. */
  public static final String OP_BIND_PROXY_THREAD_LOCALS = "bindAndCapturePrevious";

  /** Log operation identifier for restoring proxy ThreadLocal state. */
  public static final String OP_RESTORE_PROXY_THREAD_LOCALS = "restorePrevious";

  /** Log operation identifier for retrieving proxy managed entity class. */
  public static final String OP_PROXY_GET_ENTITY_CLASS = "getEntityClass";

  /** Log operation identifier for top-level proxy InvocationHandler dispatch. */
  public static final String OP_PROXY_INVOKE = "invoke";

  /** Log operation identifier for executing protected proxy endpoint pipeline. */
  public static final String OP_PROXY_PROTECTED_DISPATCH = "invokeProtectedOperation";

  /** Log operation identifier for finalizing successful proxy execution. */
  public static final String OP_PROXY_FINALIZE_SUCCESS = "finalizeSuccessfulInvocation";

  /** Log operation identifier for recording failed proxy execution outcome. */
  public static final String OP_PROXY_RECORD_FAILURE = "recordFailureOutcome";

  /** Log operation identifier for recording circuit breaker failure telemetry. */
  public static final String OP_PROXY_RECORD_CIRCUIT_FAILURE = "recordCircuitFailureIfPresent";

  /** Log operation identifier for recording successful proxy outcome telemetry. */
  public static final String OP_PROXY_RECORD_SUCCESS = "recordSuccessOutcome";

  /** Log operation identifier for dispatching target override/special/CRUD operation. */
  public static final String OP_PROXY_EXECUTE_OPERATION = "executeOperation";

  /** Log operation identifier for handling standard java.lang.Object proxy calls. */
  public static final String OP_PROXY_HANDLE_OBJECT_METHOD = "handleObjectStandardMethod";

  /** Log operation identifier for retry-wrapped proxy execution. */
  public static final String OP_PROXY_EXECUTE_RETRY = "executeWithRetryIfConfigured";

  /** Log operation identifier for individual Resilience4j retry attempts. */
  public static final String OP_PROXY_INVOKE_RETRY = "invokeForRetry";

  /** Log operation identifier for acquiring runtime security/resilience guards prior to dispatch. */
  public static final String OP_PREPARE_PROTECTED_GUARDS = "prepareProtectedGuards";

  /** Log operation identifier for finalizing response transforms after guard execution. */
  public static final String OP_FINALIZE_GUARD_SUCCESS = "finalizeGuardSuccess";

  /** Log operation identifier for recording guard cleanup and failure metrics. */
  public static final String OP_RECORD_GUARD_FAILURE = "recordGuardFailure";

  /** Log operation identifier for acquiring idempotency lock and datasource context cleanly. */
  public static final String OP_ACQUIRE_IDEMPOTENCY_AND_DS =
      "acquireIdempotencyAndBindDataSource";

  /** Log operation identifier for releasing an acquired Resilience4j circuit breaker permit. */
  public static final String OP_PROXY_RELEASE_CB_PERMIT =
      "releaseCircuitBreakerPermissionIfAcquired";

  /** Log operation identifier for resolving request locale from HTTP headers. */
  public static final String OP_RESOLVE_LOCALE = "resolveLocale";

  /** Log operation identifier for resolving configured supported locale tags. */
  public static final String OP_RESOLVE_CONFIGURED_TAGS = "resolveConfiguredTagsList";

  /** Log operation identifier for resolving configured default language tag. */
  public static final String OP_RESOLVE_CONFIGURED_DEFAULT_TAG = "resolveConfiguredDefaultTag";

  /** Log operation identifier for unsupported mutable locale assignment attempt. */
  public static final String OP_SET_LOCALE = "setLocale";

  /** Log operation identifier for creating Spring LocaleResolver dynamic proxy. */
  public static final String OP_CREATE_LOCALE_PROXY = "createProxy";

  /** Log operation identifier for resolving configured fallback Locale object. */
  public static final String OP_RESOLVE_DEFAULT_LOCALE = "resolveConfiguredDefaultLocale";

  /** Log operation identifier for matching Accept-Language header against supported locales. */
  public static final String OP_MATCH_ACCEPT_LANGUAGE = "matchFromAcceptLanguage";

  /** Log operation identifier for fault-tolerant LanguageRange parsing. */
  public static final String OP_PARSE_LANGUAGE_RANGES = "parseLanguageRangesSafe";

  /** Log operation identifier for matching single language tag against supported locales. */
  public static final String OP_MATCH_SUPPORTED_LOCALE = "matchSupportedLocale";

  /** Log operation identifier for assembling configured Locale list. */
  public static final String OP_GET_SUPPORTED_LOCALES = "getSupportedLocalesList";

  /** Log operation identifier for appending non-blank language tags into Locale list. */
  public static final String OP_ADD_LOCALE_IF_VALID = "addLocaleIfValid";
}
