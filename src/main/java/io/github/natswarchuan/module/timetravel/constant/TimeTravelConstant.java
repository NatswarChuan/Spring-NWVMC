package io.github.natswarchuan.module.timetravel.constant;

/**
 * Constants for the Audit Trail Time-Travel and State Reconstruction Subsystem.
 * Contains query parameters, error codes, and logging formats.
 *
 * @author NatswarChuan
 */
public final class TimeTravelConstant {

  private TimeTravelConstant() {
    // Private constructor to prevent instantiation in utility class
  }

  /**
   * HTTP query parameter name for the target historical timestamp.
   */
  public static final String PARAM_AS_OF = "asOf";

  /**
   * Base endpoint path for the time-travel inspection API.
   */
  public static final String ENDPOINT_TIME_TRAVEL = "/api/v1/system/time-travel";

  /**
   * Error message when target entity is not found for time-travel.
   */
  public static final String ERR_ENTITY_NOT_FOUND = "error.timetravel.entity_not_found";

  /**
   * Error message when requested asOf timestamp is in the future.
   */
  public static final String ERR_FUTURE_TIMESTAMP = "error.timetravel.future_timestamp";

  /**
   * Error message when timestamp string cannot be parsed into UTC Instant.
   */
  public static final String ERR_INVALID_TIMESTAMP_FORMAT = "error.timetravel.invalid_timestamp_format";

  /**
   * Error message when historical state reconstruction fails.
   */
  public static final String ERR_RECONSTRUCTION_FAILED = "error.timetravel.reconstruction_failed";

  /**
   * Log message on start of time-travel state reconstruction.
   */
  public static final String LOG_RECONSTRUCTION_START = "Starting historical state reconstruction for entity: {} with id: {} as of: {}";

  /**
   * Log message on completion of time-travel state reconstruction.
   */
  public static final String LOG_RECONSTRUCTION_COMPLETE = "Finished historical state reconstruction for entity: {} with id: {}. Applied diffs count: {}";

  /**
   * HTTP 200 OK response code string.
   */
  public static final String RESPONSE_CODE_200 = "200";

  /**
   * HTTP 400 Bad Request response code string.
   */
  public static final String RESPONSE_CODE_400 = "400";

  /**
   * HTTP 404 Not Found response code string.
   */
  public static final String RESPONSE_CODE_404 = "404";

  /**
   * Description for 200 OK response.
   */
  public static final String RESPONSE_DESC_200 = "Historical entity snapshot reconstructed successfully";

  /**
   * Description for 404 Not Found response.
   */
  public static final String RESPONSE_DESC_404 = "Target entity not found for time travel reconstruction";

  /**
   * Summary for OpenAPI documentation.
   */
  public static final String OPENAPI_TIME_TRAVEL_SUMMARY = "Reconstruct historical entity state at specific timestamp";

  /**
   * Description for OpenAPI documentation.
   */
  public static final String OPENAPI_TIME_TRAVEL_DESCRIPTION = "Traverses CDC audit trail diffs backward to reconstruct exact historical state at asOf timestamp.";
}

