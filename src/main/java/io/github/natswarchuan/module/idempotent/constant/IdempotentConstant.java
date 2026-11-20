package io.github.natswarchuan.module.idempotent.constant;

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
    // Private constructor to prevent instantiation in utility class
  }

  /**
   * Default HTTP request header carrying the idempotency key.
   */
  public static final String HEADER_IDEMPOTENCY_KEY = "X-Idempotency-Key";

  /**
   * HTTP response header indicating whether cached idempotent response was returned.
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

  /** Key namespace prefix separating AOP in-flight tokens from HTTP idempotency entries. */
  public static final String PREFIX_AOP_KEY = "aop:";
}

