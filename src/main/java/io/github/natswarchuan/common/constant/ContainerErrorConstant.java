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

  /** Message when request lacks valid authentication credentials (401). */
  public static final String MSG_401 = "Authentication is required to access this resource";

  /** Message when authenticated caller lacks required permissions (403). */
  public static final String MSG_403 = "You do not have permission to perform this action";

  /** Message when request Content-Type media type is not supported (415). */
  public static final String MSG_415 = "Content-Type media type is not supported";

  /** Message when client request rate limit is exceeded (429). */
  public static final String MSG_429 = "Too many requests. Please slow down and try again";

  /** Message when upstream service or dependency is temporarily unavailable (503). */
  public static final String MSG_503 = "Service is temporarily unavailable. Please retry shortly";

  /** Message when requested response representation is not acceptable (406). */
  public static final String MSG_406 = "Requested response media type is not acceptable";

  /** Message when request conflicts with current resource state (409). */
  public static final String MSG_409 = "Request conflicts with the current state of the resource";

  /** Message when request precondition headers fail (412). */
  public static final String MSG_412 = "Request precondition failed";

  /** Message when request content is syntactically valid but unprocessable (422). */
  public static final String MSG_422 = "Request payload could not be processed";

  /** Message when upstream gateway returned an invalid response (502). */
  public static final String MSG_502 = "Bad gateway response received from upstream service";

  /** Message when upstream gateway timed out (504). */
  public static final String MSG_504 = "Upstream gateway timed out while processing request";
}

