package io.github.natswarchuan.common.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining keys and default parameters for the Retry and Resilience subsystem.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class RetryConstant {

  private RetryConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Default maximum retry attempts (3 attempts). */
  public static final int DEFAULT_MAX_ATTEMPTS = 3;

  /** Default wait duration between retries in milliseconds (500ms). */
  public static final long DEFAULT_WAIT_DURATION_MS = 500L;

  /** Default backoff multiplier (2.0x exponential backoff). */
  public static final double DEFAULT_BACKOFF_MULTIPLIER = 2.0d;

  /** Error code for exhausted retry attempts. */
  public static final String ERR_RETRY_EXHAUSTED = "error.resilience.retry_exhausted";

  /** Default message when all retry attempts fail. */
  public static final String MSG_RETRY_EXHAUSTED = "Operation failed and exhausted all configured retry attempts.";

  /** Log message on retry attempt execution. */
  public static final String LOG_RETRY_ATTEMPT = "Execution failed on retry attempt={}/{}, waiting {}ms before retry. Reason={}";

  /** Log message when retry policy exhausts completely. */
  public static final String LOG_RETRY_EXHAUSTED = "Retry policy exhausted all {} attempts for operation={}";
}

