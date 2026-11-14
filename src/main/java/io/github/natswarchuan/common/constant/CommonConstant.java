package io.github.natswarchuan.common.constant;

/**
 * A core set of shared constants across the entire system.
 *
 * <p>Strictly follow the Zero Hard-Code & Zero Magic Number/String rules.
 * @author NatswarChuan
 */
public final class CommonConstant {

  private CommonConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Error message when attempting to instantiate a utility class or constant class. */
  public static final String MSG_UTILITY_CLASS =
      "This is a constant or utility class and cannot be instantiated";

  /** Hash comment symbol. */
  public static final String HASH_SYMBOL = "#";

  /** Regular expression for splitting text lines by CRLF or LF. */
  public static final String REGEX_SPLIT_LINES = "\\r?\\n";

  /** Standard newline character. */
  public static final String NEW_LINE = "\n";

  /** Standard empty string. */
  public static final String EMPTY_STRING = "";

  /** A period separates the relationship path (e.g. category.name). */
  public static final String DOT_SEPARATOR = ".";

  /** Period-separating regular expression. */
  public static final String DOT_REGEX = "\\.";

  /** Commas separate the list of values. */
  public static final String COMMA_SEPARATOR = ",";

  /** Dashes separate words in kebab-case URLs. */
  public static final String HYPHEN_SEPARATOR = "-";

  /** Underscores separate words in snake_case names. */
  public static final String UNDERSCORE_SEPARATOR = "_";

  /** URI path slash. */
  public static final String SLASH_SEPARATOR = "/";

  /** SQL relative search wildcard LIKE. */
  public static final String SQL_LIKE_WILDCARD = "%";

  /** Sequence of lowercase English vowels. */
  public static final String LOWERCASE_VOWELS = "aeiou";

  /** The key stores the trace code in the SLF4J MDC. */
  public static final String KEY_TRACE_ID = "traceId";

  /** The key stores the active span identifier in the SLF4J MDC. */
  public static final String KEY_SPAN_ID = "spanId";

  /** The key stores the parent span identifier in the SLF4J MDC. */
  public static final String KEY_PARENT_SPAN_ID = "parentSpanId";

  /** Standard W3C TraceContext protocol version (00). */
  public static final String DEFAULT_W3C_VERSION = "00";

  /** Standard W3C TraceContext trace flags indicating sampled (01). */
  public static final String DEFAULT_W3C_FLAGS = "01";

  /** The Bean name provides implementer information for JPA Auditing. */
  public static final String BEAN_AUDITOR_PROVIDER = "auditorProvider";

  /** Framework property configuration prefix in application.yml. */
  public static final String CONFIG_PREFIX_FRAMEWORK = "app.framework";

  /** Default suffix of Controller interface name. */
  public static final String CONTROLLER_SUFFIX = "Controller";

  /** The default suffix of the Entity entity class name. */
  public static final String ENTITY_SUFFIX = "Entity";

  /** English plural suffixes end in ies. */
  public static final String PLURAL_IES_SUFFIX = "ies";

  /** English plural suffixes end in es. */
  public static final String PLURAL_ES_SUFFIX = "es";

  /** English plural suffixes end in s. */
  public static final String PLURAL_S_SUFFIX = "s";

  /** Singular English suffixes end in y. */
  public static final String SINGULAR_Y_SUFFIX = "y";

  /** Word suffixes ending in ch. */
  public static final String SUFFIX_CH = "ch";

  /** Word suffixes ending in sh. */
  public static final String SUFFIX_SH = "sh";

  /** Word suffixes ending in x. */
  public static final String SUFFIX_X = "x";

  /** Word suffixes ending in s. */
  public static final String SUFFIX_S = "s";

  /** Word suffixes ending in z. */
  public static final String SUFFIX_Z = "z";

  /** JavaBean standard getter method prefix. */
  public static final String GETTER_PREFIX = "get";

  /** JavaBean standard boolean getter method prefix. */
  public static final String IS_PREFIX = "is";

  /** JavaBean standard setter method prefix. */
  public static final String SETTER_PREFIX = "set";

  /** The method name gets the class of the object. */
  public static final String METHOD_GET_CLASS = "getClass";

  /** Method name toString. */
  public static final String METHOD_TO_STRING = "toString";

  /** Method name hashCode. */
  public static final String METHOD_HASH_CODE = "hashCode";

  /** Method name equals. */
  public static final String METHOD_EQUALS = "equals";

  /** Method name getPage on AutoApiController. */
  public static final String METHOD_GET_PAGE = "getPage";

  /** Method name getKeysetPage on AutoApiController. */
  public static final String METHOD_GET_KEYSET_PAGE = "getKeysetPage";

  /** Method name getAll on AutoApiController. */
  public static final String METHOD_GET_ALL = "getAll";

  /** Method name count on AutoApiController. */
  public static final String METHOD_COUNT = "count";

  /** Method name exists on AutoApiController. */
  public static final String METHOD_EXISTS = "exists";

  /** Aggregate method name on AutoApiController. */
  public static final String METHOD_AGGREGATE = "aggregate";

  /** Method name findDistinctValues on AutoApiController. */
  public static final String METHOD_GET_DISTINCT = "findDistinctValues";

  /** Method name findTopRecords on AutoApiController. */
  public static final String METHOD_GET_TOP = "findTopRecords";

  /** Method name getMetadata on AutoApiController. */
  public static final String METHOD_GET_METADATA = "getMetadata";

  /** Method name getById on AutoApiController. */
  public static final String METHOD_GET_BY_ID = "getById";

  /** Method name create on AutoApiController. */
  public static final String METHOD_CREATE = "create";

  /** Method name createBatch on AutoApiController. */
  public static final String METHOD_CREATE_BATCH = "createBatch";

  /** Upsert method name on AutoApiController. */
  public static final String METHOD_UPSERT = "upsert";

  /** UpsertBatch method name on AutoApiController. */
  public static final String METHOD_UPSERT_BATCH = "upsertBatch";

  /** Update method name on AutoApiController. */
  public static final String METHOD_UPDATE = "update";

  /** Patch method name on AutoApiController. */
  public static final String METHOD_PATCH = "patch";

  /** Method name deleteById on AutoApiController. */
  public static final String METHOD_DELETE_BY_ID = "deleteById";

  /** Method name deleteBatch on AutoApiController. */
  public static final String METHOD_DELETE_BATCH = "deleteBatch";

  /** Method name restoreById on AutoApiController. */
  public static final String METHOD_RESTORE_BY_ID = "restoreById";

  /** Method name transitionState on AutoApiController. */
  public static final String METHOD_TRANSITION_STATE = "transitionState";

  /** Method name adjustNumericField on AutoApiController. */
  public static final String METHOD_ADJUST_NUMERIC_FIELD = "adjustNumericField";

  /** Method name updateBatchByFilter on AutoApiController. */
  public static final String METHOD_UPDATE_BATCH_BY_FILTER = "updateBatchByFilter";

  /** Method name cloneEntity on AutoApiController. */
  public static final String METHOD_CLONE_ENTITY = "cloneEntity";

  /** Method name groupByAnalytics on AutoApiController. */
  public static final String METHOD_GROUP_BY_ANALYTICS = "groupByAnalytics";

  /** Method name exportCsv on AutoApiController. */
  public static final String METHOD_EXPORT_CSV = "exportCsv";

  /** Method name securityFilterChain. */
  public static final String METHOD_SECURITY_FILTER_CHAIN = "securityFilterChain";

  /** Method name configureSecurityHeaders. */
  public static final String METHOD_CONFIGURE_SECURITY_HEADERS = "configureSecurityHeaders";

  /** Method name configureAuthorizedRequests. */
  public static final String METHOD_CONFIGURE_AUTHORIZED_REQUESTS = "configureAuthorizedRequests";

  /** Stream method name on Controller. */
  public static final String METHOD_STREAM = "stream";

  /** Method name getTypeScriptDefinition on AutoApiController. */
  public static final String METHOD_GET_SCHEMA_TYPESCRIPT = "getTypeScriptDefinition";

  /** Method name getEntityJsonSchema on AutoApiController. */
  public static final String METHOD_GET_SCHEMA_JSON = "getEntityJsonSchema";

  /** The name Bean RestClient is commonly used for calls outside the system. */
  public static final String BEAN_REST_CLIENT = "restClient";

  /** JavaBean class property name. */
  public static final String PROPERTY_CLASS = "class";

  /** The default identifier field name of the entity. */
  public static final String FIELD_ID = "id";

  /** Field name identifying a method. */
  public static final String FIELD_METHOD = "method";

  /** The entity's default soft delete flag field name. */
  public static final String FIELD_DELETED = "deleted";

  /** Default creation time field name. */
  public static final String FIELD_CREATED_AT = "createdAt";

  /** Default update time field name. */
  public static final String FIELD_UPDATED_AT = "updatedAt";

  /**Integer value -1. */
  public static final int NEGATIVE_ONE = -1;

  /** Long integer value -1L. */
  public static final long NEGATIVE_ONE_LONG = -1L;

  /** Integer value 0. */
  public static final int ZERO = 0;

  /** Long integer value 0L. */
  public static final long ZERO_LONG = 0L;

  /** Integer value 1. */
  public static final int ONE = 1;

  /** Integer value 2. */
  public static final int TWO = 2;

  /** Integer value 3. */
  public static final int THREE = 3;

  /** Integer value 4. */
  public static final int FOUR = 4;

  /** Integer value 5. */
  public static final int FIVE = 5;

  /** Integer value 6. */
  public static final int SIX = 6;

  /** Integer value 7. */
  public static final int SEVEN = 7;

  /** Integer value 8. */
  public static final int EIGHT = 8;

  /** Default page number when paging. */
  public static final int DEFAULT_PAGE_NUMBER = 0;

  /** Default page size when paging. */
  public static final int DEFAULT_PAGE_SIZE = 20;

  /** Maximum allowed page size to preserve memory. */
  public static final int MAX_PAGE_SIZE = 200;

  /** Default chunk size for batch ingestion and processing. */
  public static final int DEFAULT_CHUNK_SIZE = 100;

  /** Maximum depth when recursively mapping entity relationships to prevent endless loops. */
  public static final int MAX_RELATIONSHIP_DEPTH = 1;

  /** The sorting direction is ascending. */
  public static final String SORT_ASC = "asc";

  /** The sorting trend is descending. */
  public static final String SORT_DESC = "desc";

  /** Method name for chunked batch execution. */
  public static final String METHOD_BATCH_CHUNKED = "batchChunked";

  /** Successful response status code. */
  public static final String CODE_SUCCESS = "SUCCESS";

  /** Default success response message. */
  public static final String MSG_SUCCESS = "Operation completed successfully";

  /** System default implementer for JPA Auditing. */
  public static final String SYSTEM_AUDITOR = "SYSTEM";

  /** The system's default base package serves to scan the Controller Proxy interface. */
  public static final String BASE_SCAN_PACKAGE = "io.github.natswarchuan";

  /** Default operating state. */
  public static final String STATUS_ACTIVE = "ACTIVE";

  /** Standard status field name on domain entities. */
  public static final String FIELD_STATUS = "status";

  /** Default diagnostic payload field key for batch error reporting. */
  public static final String FIELD_PAYLOAD = "payload";

  /** Constant to turn off the unchecked generic cast warning. */
  public static final String SUPPRESS_UNCHECKED = "unchecked";

  /** Constant that disables rawtypes warnings. */
  public static final String SUPPRESS_RAWTYPES = "rawtypes";

  /** HTTP GET method. */
  public static final String HTTP_METHOD_GET = "GET";

  /** HTTP POST method. */
  public static final String HTTP_METHOD_POST = "POST";

  /** HTTP PUT method. */
  public static final String HTTP_METHOD_PUT = "PUT";

  /** HTTP PATCH method. */
  public static final String HTTP_METHOD_PATCH = "PATCH";

  /** HTTP DELETE method. */
  public static final String HTTP_METHOD_DELETE = "DELETE";

  /** HTTP OPTIONS method. */
  public static final String HTTP_METHOD_OPTIONS = "OPTIONS";

  /** Field name field path attribute fieldPath. */
  public static final String FIELD_FIELD_PATH = "fieldPath";

  /** Method name for controller entity health inspection. */
  public static final String METHOD_GET_ENTITY_HEALTH = "getEntityHealth";

  /** Method name for bulk importing CSV data. */
  public static final String METHOD_IMPORT_CSV = "importCsv";

  /** Method name for bulk importing JSON Lines (JSONL) data. */
  public static final String METHOD_IMPORT_JSONL = "importJsonl";

  /** Method name for RFC 6902 JSON Patch evaluation. */
  public static final String METHOD_PATCH_RFC6902 = "patchRfc6902";

  /** Method name for exporting data as JSON Lines (JSONL / NDJSON). */
  public static final String METHOD_EXPORT_JSONL = "exportJsonl";

  /** Method name for comparing differences between two entities. */
  public static final String METHOD_COMPARE_ENTITY_DIFF = "compareEntityDiff";

  /** Entity difference type: field values modified. */
  public static final String DIFF_TYPE_MODIFIED = "MODIFIED";

  /** Entity difference type: field value added in target. */
  public static final String DIFF_TYPE_ADDED = "ADDED";

  /** Entity difference type: field value removed in target. */
  public static final String DIFF_TYPE_REMOVED = "REMOVED";

  /** RFC 6902 operation: replace. */
  public static final String OP_REPLACE = "replace";

  /** RFC 6902 operation: test. */
  public static final String OP_TEST = "test";

  /** RFC 6902 operation: copy. */
  public static final String OP_COPY = "copy";

  /** RFC 6902 operation: move. */
  public static final String OP_MOVE = "move";

  /** RFC 6902 operation: remove. */
  public static final String OP_REMOVE = "remove";

  /** RFC 6902 operation: add. */
  public static final String OP_ADD = "add";

  /** Method name for arbitrary depth nested sub-resource navigation. */
  public static final String METHOD_NAVIGATE_SUB_RESOURCES = "navigateSubResources";

  /** Constant literal for null or uninitialized target descriptor. */
  public static final String LITERAL_NULL_TARGET = "NullTarget";

  /** Minimum supported Java major version required by the framework (Java 21 LTS). */
  public static final int MINIMUM_REQUIRED_JAVA_VERSION = 21;

  /** Error code raised when host JVM runtime is below Java 21. */
  public static final String ERR_UNSUPPORTED_JAVA_VERSION = "ERR_UNSUPPORTED_JAVA_VERSION";

  /** Message template describing Java version rejection. */
  public static final String MSG_UNSUPPORTED_JAVA_VERSION =
      "Controller-To-API Framework strictly requires Java 21 or higher. Detected Java version: ";

  /** URL protocol identifier for local filesystem resources. */
  public static final String PROTOCOL_FILE = "file";

  /** URL protocol identifier for JAR archive resources. */
  public static final String PROTOCOL_JAR = "jar";

  /** Prefix for file URL specifications inside JAR URLs. */
  public static final String FILE_URL_PREFIX = "file:";

  /** Prefix for Spring Boot 3.2+ nested JAR URL specifications. */
  public static final String NESTED_URL_PREFIX = "nested:";

  /** Separator character between JAR archive path and internal entry path. */
  public static final String JAR_URL_SEPARATOR = "!";

  /** File extension suffix for compiled Java bytecode files. */
  public static final String CLASS_FILE_SUFFIX = ".class";

  /** Internal prefix for application classes packaged inside a Spring Boot executable JAR. */
  public static final String BOOT_INF_CLASSES_PREFIX = "BOOT-INF/classes/";

  /** Colon character used in Windows drive letter paths. */
  public static final char COLON_CHAR = ':';
}
