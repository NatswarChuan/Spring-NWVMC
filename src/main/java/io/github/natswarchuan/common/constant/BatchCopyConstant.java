package io.github.natswarchuan.common.constant;

/**
 * Shared boundary constants for detached graph copying, chunked batch limits, sub-resource
 * traversal guardrails, virtual-thread termination timeouts, and GraphQL expansion ceilings.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class BatchCopyConstant {

  /** Maximum cause-chain depth inspected when classifying batch persistence exceptions. */
  public static final int MAX_CAUSE_WALK_DEPTH = 16;

  /** Reflective FQCN matching Spring DataAccessException without compile-time import. */
  public static final String CLASS_SPRING_DATA_ACCESS_EXCEPTION =
      "org.springframework.dao.DataAccessException";

  /** Reflective FQCN matching Spring TransactionException without compile-time import. */
  public static final String CLASS_SPRING_TRANSACTION_EXCEPTION =
      "org.springframework.transaction.TransactionException";

  /** Error format reporting failed chunk row index range. */
  public static final String FORMAT_CHUNK_ERROR_RANGE = "chunk[%d..%d]: %s";

  private BatchCopyConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Maximum recursive depth allowed during detached object graph cloning. */
  public static final int MAX_DETACHED_COPY_DEPTH = 32;

  /** Maximum chunk size permitted per isolated {@code REQUIRES_NEW} batch transaction. */
  public static final int MAX_CHUNK_BATCH_SIZE = 1000;

  /** Maximum traversal segment depth permitted on nested sub-resource endpoints. */
  public static final int MAX_SUBRESOURCE_DEPTH = 6;

  /** Maximum collection size expanded in memory during nested sub-resource traversal. */
  public static final int MAX_SUBRESOURCE_COLLECTION_SIZE = 1000;

  /** Standard tenant field key persisted in audit snapshots. */
  public static final String FIELD_TENANT_ID = "tenantId";

  /** Standard owner field key persisted in audit snapshots. */
  public static final String FIELD_OWNER_ID = "ownerId";

  /** GraphQL line-comment start character ({@code '#'}). */
  public static final char CHAR_HASH = '#';

  /** Reflective unwrapping getter on Spring {@code TransactionAwareCacheDecorator}. */
  public static final String METHOD_GET_TARGET_CACHE = "getTargetCache";

  /** Maximum request body payload size read by {@code AutoBodyMethodArgumentResolver} ({@code 10 MiB}). */
  public static final int MAX_AUTO_BODY_BYTES = 10 * 1024 * 1024;

  /** Error key emitted when an inbound JSON body exceeds {@link #MAX_AUTO_BODY_BYTES}. */
  public static final String ERR_BODY_TOO_LARGE = "error.request.body_too_large";

  /** Spring property controlling Swagger UI activation. */
  public static final String PROP_SPRINGDOC_SWAGGER_ENABLED = "springdoc.swagger-ui.enabled";

  /** Fallback method name for Spring Security 6.5+ Permissions-Policy header configuration. */
  public static final String METHOD_PERMISSIONS_POLICY_HEADER = "permissionsPolicyHeader";

  /** Method name retrieving builder configuration from Spring MVC handler mapping. */
  public static final String METHOD_GET_BUILDER_CONFIGURATION = "getBuilderConfiguration";

  /** Method name attaching builder options to {@code RequestMappingInfo.Builder}. */
  public static final String METHOD_OPTIONS = "options";

  /** Maximum cached camelCase-to-kebab-case conversions held in memory. */
  public static final int MAX_KEBAB_CASE_CACHE_SIZE = 4096;

  /** Maximum expanded GraphQL query byte length after single-pass variable substitution. */
  public static final int MAX_GRAPHQL_EXPANDED_QUERY_BYTES = 65_536;

  /** Graceful shutdown termination timeout applied reflectively on virtual-thread executors. */
  public static final long VIRTUAL_THREAD_TERMINATION_TIMEOUT_MILLIS = 5000L;

  /** Reflective setter name on {@code SimpleAsyncTaskExecutor} (Spring 6.1+). */
  public static final String METHOD_SET_TASK_TERMINATION_TIMEOUT = "setTaskTerminationTimeout";

  /** Error key emitted when sub-resource traversal depth exceeds {@link #MAX_SUBRESOURCE_DEPTH}. */
  public static final String ERR_SUBRESOURCE_DEPTH_EXCEEDED = "error.subresource.depth_exceeded";

  /** Error key emitted when sub-resource collection size exceeds {@link #MAX_SUBRESOURCE_COLLECTION_SIZE}. */
  public static final String ERR_SUBRESOURCE_SIZE_EXCEEDED = "error.subresource.size_exceeded";

  /** Reflective tenant getter checked when recording audit trail scope metadata. */
  public static final String METHOD_GET_TENANT_ID = "getTenantId";

  /** Reflective owner getter checked when recording audit trail scope metadata. */
  public static final String METHOD_GET_OWNER_ID = "getOwnerId";
}
