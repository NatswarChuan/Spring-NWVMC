package io.github.natswarchuan.common.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining keys and messages for the Custom Endpoint subsystem.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class CustomEndpointConstant {

  private CustomEndpointConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Default path prefix for custom endpoints when not explicitly specified. */
  public static final String DEFAULT_CUSTOM_PATH = "/custom";

  /** Error code when target delegate Spring bean is not found in context. */
  public static final String ERR_DELEGATE_BEAN_NOT_FOUND = "error.custom_endpoint.bean_not_found";

  /** Error code when target delegate method is not found on delegate bean. */
  public static final String ERR_DELEGATE_METHOD_NOT_FOUND = "error.custom_endpoint.method_not_found";

  /** Error code when invocation of delegate method fails. */
  public static final String ERR_DELEGATE_INVOCATION_FAILED = "error.custom_endpoint.invocation_failed";

  /** Log message starting custom endpoint execution. */
  public static final String LOG_START_CUSTOM_ENDPOINT = "Starting custom endpoint invocation: path={}, method={}, bean={}, delegateMethod={}";

  /** Log message completing custom endpoint execution. */
  public static final String LOG_FINISH_CUSTOM_ENDPOINT = "Finished custom endpoint invocation successfully: path={}, delegateMethod={}";
}

