package io.github.natswarchuan.common.context;

import java.io.PrintWriter;
import java.util.Collection;

/**
 * Pure Java HTTP response contract abstracting servlet namespaces (jakarta vs javax).
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public interface DynamicHttpResponse {

  /**
   * Sets response status code.
   *
   * @param statusCode numeric HTTP status
   */
  void setStatus(int statusCode);

  /**
   * Gets current response status code.
   *
   * @return numeric status code
   */
  int getStatus();

  /**
   * Sets HTTP response header.
   *
   * @param name header name
   * @param value header value
   */
  void setHeader(String name, String value);

  /**
   * Adds an HTTP response header.
   *
   * @param name header name
   * @param value header value
   */
  void addHeader(String name, String value);

  /**
   * Gets header value.
   *
   * @param name header name
   * @return header value or null
   */
  String getHeader(String name);

  /**
   * Sets response Content-Type.
   *
   * @param contentType MIME type string
   */
  void setContentType(String contentType);

  /**
   * Sets response character encoding.
   *
   * @param charset character encoding name
   */
  void setCharacterEncoding(String charset);

  /**
   * Gets response print writer.
   *
   * @return print writer instance
   * @throws Exception when writer cannot be acquired
   */
  PrintWriter getWriter() throws Exception;

  /**
   * Checks whether response status or headers have already been committed to the client stream.
   *
   * @return {@code true} if response has already been committed
   */
  default boolean isCommitted() {
    return false;
  }

  /**
   * Unwraps underlying raw native servlet response object (jakarta or javax).
   *
   * @return raw response instance
   */
  Object getNativeResponse();
}
