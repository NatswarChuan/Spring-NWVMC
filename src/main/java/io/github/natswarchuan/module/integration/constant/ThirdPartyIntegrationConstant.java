package io.github.natswarchuan.module.integration.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining headers, error codes, and parameters for third-party HTTP integrations.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class ThirdPartyIntegrationConstant {

  private ThirdPartyIntegrationConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Default connection timeout in seconds. */
  public static final int DEFAULT_CONNECT_TIMEOUT_SECONDS = 5;

  /** Default read timeout in seconds. */
  public static final int DEFAULT_READ_TIMEOUT_SECONDS = 15;

  /** Error code for third party communication failure. */
  public static final String ERR_THIRD_PARTY_CALL_FAILED = "error.integration.third_party_failed";

  /** Default message on third party call failure. */
  public static final String MSG_THIRD_PARTY_CALL_FAILED = "Third-party external service invocation failed.";

  /** Validation message when request DTO is null. */
  public static final String MSG_REQUEST_REQUIRED = "ThirdPartyCallRequestDto must not be null";

  /** Exception prefix for service name. */
  public static final String MSG_FAIL_PREFIX = "Failed to communicate with external service [";

  /** Exception suffix for service name. */
  public static final String MSG_FAIL_SUFFIX = "]";

  /** Exception delimiter between service name and failure details. */
  public static final String MSG_FAIL_DELIMITER = "]: ";

  /** Log template on initiating outbound third party call. */
  public static final String LOG_OUTBOUND_CALL_START = "Starting outbound third-party request to service={}, uri={}";

  /** Log template on successfully completing outbound third party call. */
  public static final String LOG_OUTBOUND_CALL_SUCCESS = "Finished outbound third-party request to service={}, durationMs={}";

  /** Log template on third party call failure. */
  public static final String LOG_OUTBOUND_CALL_FAILURE = "Outbound third-party request failed for service={}: {}";

  /** Maximum allowed third-party HTTP response body size (5 MiB). */
  public static final int MAX_RESPONSE_BODY_BYTES = 5 * 1024 * 1024;

  /** Read buffer chunk size when bounding outbound HTTP response streams. */
  public static final int RESPONSE_BUFFER_BYTES = 8192;

  /** Error summary emitted when an outbound response exceeds {@link #MAX_RESPONSE_BODY_BYTES}. */
  public static final String MSG_RESPONSE_TOO_LARGE =
      "Third-party response body exceeded maximum allowed size (5 MiB)";

  /** Error summary emitted when outbound URL fails SSRF validation. */
  public static final String MSG_OUTBOUND_SSRF_BLOCKED =
      "Outbound request target blocked by SSRF security policy";
}
