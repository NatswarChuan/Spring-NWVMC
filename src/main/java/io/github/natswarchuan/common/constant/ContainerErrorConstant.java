package io.github.natswarchuan.common.constant;

/**
 * Collection of Servlet Container layer and Tomcat layer error handling constants for Spring MVC.
 * @author NatswarChuan
 */
public final class ContainerErrorConstant {

  private ContainerErrorConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Servlet Container default error navigation path. */
  public static final String ERROR_PATH = "/error";

  /** The property stores the error status code in HttpServletRequest. */
  public static final String ATTR_STATUS_CODE = "jakarta.servlet.error.status_code";

  /** Message when path not found. */
  public static final String MSG_NOT_FOUND = "The requested endpoint or resource does not exist";

  /** Alias constant for HTTP 404 message. */
  public static final String MSG_404 = MSG_NOT_FOUND;

  /** Message when the request is invalid at the protocol layer. */
  public static final String MSG_BAD_REQUEST = "Malformed HTTP request syntax or parameters";

  /** Alias constant for HTTP 400 message. */
  public static final String MSG_400 = MSG_BAD_REQUEST;

  /** Message when HTTP method is not allowed. */
  public static final String MSG_METHOD_NOT_ALLOWED = "HTTP method is not supported for this endpoint";

  /** Alias constant for HTTP 405 message. */
  public static final String MSG_405 = MSG_METHOD_NOT_ALLOWED;

  /** Message when the data size sent is too large. */
  public static final String MSG_PAYLOAD_TOO_LARGE = "Request payload exceeds the maximum allowed limit";

  /** Alias constant for HTTP 413 message. */
  public static final String MSG_413 = MSG_PAYLOAD_TOO_LARGE;

  /** Message when request headers exceed size limit. */
  public static final String MSG_431 = "Request header fields exceed the maximum allowed limit";

  /** Default internal server error message. */
  public static final String MSG_INTERNAL_ERROR = "Internal container error occurred while processing request";

  /** Alias constant for HTTP 500 message. */
  public static final String MSG_500 = MSG_INTERNAL_ERROR;
}

