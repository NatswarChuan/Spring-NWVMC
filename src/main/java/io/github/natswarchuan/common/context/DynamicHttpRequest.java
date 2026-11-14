package io.github.natswarchuan.common.context;

import java.io.BufferedReader;
import java.io.InputStream;
import java.util.Collection;
import java.util.Enumeration;

/**
 * Pure Java HTTP request contract abstracting servlet namespaces (jakarta vs javax).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public interface DynamicHttpRequest {

  /**
   * Gets request header value.
   *
   * @param name header name
   * @return header value or null
   */
  String getHeader(String name);

  /**
   * Gets all values for a header name.
   *
   * @param name header name
   * @return enumeration of header values
   */
  Enumeration<String> getHeaders(String name);

  /**
   * Gets all header names present on the request.
   *
   * @return enumeration of header names
   */
  Enumeration<String> getHeaderNames();

  /**
   * Gets HTTP request method (GET, POST, etc.).
   *
   * @return method string
   */
  String getMethod();

  /**
   * Gets request URI path.
   *
   * @return URI path
   */
  String getRequestURI();

  /**
   * Gets query string if present.
   *
   * @return query string or null
   */
  String getQueryString();

  /**
   * Gets remote client IP address.
   *
   * @return remote client address
   */
  String getRemoteAddr();

  /**
   * Gets request parameter value.
   *
   * @param name parameter name
   * @return parameter value or null
   */
  String getParameter(String name);

  /**
   * Unwraps underlying raw native servlet request object (jakarta or javax).
   *
   * @return raw request instance
   */
  Object getNativeRequest();
}
