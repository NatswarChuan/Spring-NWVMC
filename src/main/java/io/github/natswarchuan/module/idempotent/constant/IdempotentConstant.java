package io.github.natswarchuan.module.idempotent.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants for the Declarative Distributed Idempotency Subsystem.
 * Contains header names, status codes, error identifiers, and log messages.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class IdempotentConstant {

  private IdempotentConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Default HTTP request header carrying the idempotency key.
   *
   * @deprecated Prefer RFC-style {@code Idempotency-Key} via {@code @Idempotent(headerName = ...)}
   *     (legacy default remains {@code X-Idempotency-Key} until {@code 0.2.0}).
   */
  @Deprecated(since = "0.1.6")
  public static final String HEADER_IDEMPOTENCY_KEY = "X-Idempotency-Key";

  /**
   * HTTP response header indicating whether cached idempotent response was returned for HTTP
   * {@link io.github.natswarchuan.module.idempotent.helper.IdempotencyManagerHelper} callers.
   * Note: AOP {@code @Idempotent} performs 409 in-flight/TTL key locking rather than replay.
   */
  public static final String HEADER_IDEMPOTENT_STATUS = "X-Idempotency-Status";

  /**
   * Status indicating a cached response was returned for duplicate request.
   */
  public static final String STATUS_HIT = "HIT";

  /**
   * Status indicating first-time execution of the request.
   */
  public static final String STATUS_MISS = "MISS";

  /**
   * Status indicating that the key is currently being processed by another concurrent request.
   */
  public static final String STATUS_PROCESSING = "PROCESSING";

  /**
   * Error message when idempotency key is missing on mandatory idempotent operations.
   */
  public static final String ERR_KEY_MISSING = "error.idempotency.key_missing";

  /**
   * Error message when a request re-uses an idempotency key with a mismatched body payload.
   */
  public static final String ERR_PAYLOAD_MISMATCH = "error.idempotency.payload_mismatch";

  /**
   * Error message when a request with the same idempotency key is concurrently in-flight.
   */
  public static final String ERR_CONCURRENT_PROCESSING = "error.idempotency.concurrent_processing";

  /**
   * Default validity TTL duration in seconds for idempotency records.
   */
  public static final long DEFAULT_TTL_SECONDS = 300L;

  /**
   * Algorithm used to compute payload fingerprint hashes.
   */
  public static final String HASH_ALGORITHM = "SHA-256";

  /**
   * Log message on idempotency check start.
   */
  public static final String LOG_START_CHECK = "Starting idempotency check for key: {}";

  /**
   * Log message on idempotency hit.
   */
  public static final String LOG_HIT_CACHED = "Idempotency cache HIT for key: {}. Returning cached response.";

  /**
   * Log message on idempotency registration.
   */
  public static final String LOG_REGISTER_RESPONSE = "Finished registering idempotent response for key: {} with status: {}";

  /**
   * Log message when idempotency check finds no active key and claims execution slot.
   */
  public static final String LOG_MISS_PROCEEDING = "Finished idempotency check for key: {} (MISS, processing claimed)";

  /**
   * Log message at entry of idempotent response persistence.
   */
  public static final String LOG_START_REGISTER_RESPONSE = "Starting idempotent response registration for key: {}";

  /** Key namespace prefix separating AOP in-flight tokens from HTTP idempotency entries. */
  public static final String PREFIX_AOP_KEY = "aop:";

  /** Operation name for Caffeine expiry calculation after entry creation. */
  public static final String OP_EXPIRE_AFTER_CREATE = "expireAfterCreate";

  /** Operation name for Caffeine expiry calculation after entry update. */
  public static final String OP_EXPIRE_AFTER_UPDATE = "expireAfterUpdate";

  /** Operation name for Caffeine expiry preservation after read. */
  public static final String OP_EXPIRE_AFTER_READ = "expireAfterRead";

  /** Operation name for computing non-negative remaining nanoseconds until deadline. */
  public static final String OP_COMPUTE_REMAINING_NANOS = "computeRemainingNanos";

  /** Operation name for validating non-blank client idempotency key. */
  public static final String OP_VALIDATE_NON_BLANK_KEY = "validateNonBlankKey";

  /** Operation name for idempotency evaluation entry/exit trace logging. */
  public static final String OP_EVALUATE_IDEMPOTENCY = "evaluateIdempotency";

  /** Operation name for computing concurrent idempotency bucket entry. */
  public static final String OP_COMPUTE_NEXT_ENTRY = "computeNextIdempotencyEntry";

  /** Operation name for checking record expiration status. */
  public static final String OP_IS_RECORD_VALID = "isRecordStillValid";

  /** Operation name for validating active key payload/processing conflicts. */
  public static final String OP_VALIDATE_EXISTING_CONFLICT = "validateExistingRecordConflict";

  /** Operation name for normalizing configured TTL seconds. */
  public static final String OP_RESOLVE_SAFE_TTL = "resolveSafeTtl";

  /** Operation name for computing SHA-256 payload digest. */
  public static final String OP_COMPUTE_PAYLOAD_HASH = "computePayloadHash";

  /** Operation name for claiming in-flight AOP idempotency key. */
  public static final String OP_CLAIM_IN_FLIGHT = "claimInFlightKey";

  /** Operation name for computing AOP in-flight bucket entry. */
  public static final String OP_COMPUTE_AOP_ENTRY = "computeAopInFlightEntry";

  /** Operation name for throwing AOP duplicate conflict exception. */
  public static final String OP_THROW_AOP_CONFLICT = "throwAopConflictException";

  /** Operation name for finalizing AOP in-flight key after success. */
  public static final String OP_MARK_IN_FLIGHT_COMPLETED = "markInFlightKeyCompleted";

  /** Operation name for cleaning up AOP in-flight key after failure. */
  public static final String OP_REMOVE_IN_FLIGHT_FAILURE = "removeInFlightKeyOnFailure";

  /** Operation name for invalidating all cached idempotency records. */
  public static final String OP_CLEAR_ALL = "clearAll";

  /** Operation name for assembling completed idempotency response entries. */
  public static final String OP_BUILD_COMPLETED_RECORD = "buildCompletedRecordEntry";

  /** Operation name for claiming in-flight AOP key and returning its UUIDv7 claim token. */
  public static final String OP_CLAIM_IN_FLIGHT_WITH_TOKEN = "claimInFlightKeyWithToken";

  /** Operation name for fenced completion of an AOP in-flight key matching the caller token. */
  public static final String OP_MARK_IN_FLIGHT_COMPLETED_WITH_TOKEN =
      "markInFlightKeyCompletedWithToken";

  /** Operation name for fenced failure eviction of an AOP in-flight key matching the caller token. */
  public static final String OP_REMOVE_IN_FLIGHT_FAILURE_WITH_TOKEN =
      "removeInFlightKeyOnFailureWithToken";

  /** Operation name for fenced conditional failure eviction evaluation inside bucket compute. */
  public static final String OP_FENCED_FAILURE_EVICTION = "resolveFailureEviction";

  /** Warning log template emitted when a fenced idempotency update detects stale ownership. */
  public static final String LOG_WARN_IN_FLIGHT_CLAIM_LOST =
      "Ignoring stale idempotency fencing update for key: {} (claim token mismatch)";
}

