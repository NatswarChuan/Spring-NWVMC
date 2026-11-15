package io.github.natswarchuan.common.constant;

/**
 * Pure Java media type constants replacing host framework {@code MediaType}.
 *
 * <p>Provides standardized MIME type strings without compile-time Spring dependencies.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class StandardMediaTypeConstant {

  public static final String APPLICATION_JSON = "application/json";
  public static final String TEXT_HTML = "text/html";
  public static final String ALL_VALUE = "*/*";
  public static final String APPLICATION_JSON_VALUE = "application/json";
  public static final String APPLICATION_JSON_UTF8_VALUE = "application/json;charset=UTF-8";
  public static final String APPLICATION_XML_VALUE = "application/xml";
  public static final String APPLICATION_FORM_URLENCODED_VALUE = "application/x-www-form-urlencoded";
  public static final String APPLICATION_OCTET_STREAM_VALUE = "application/octet-stream";
  public static final String MULTIPART_FORM_DATA_VALUE = "multipart/form-data";
  public static final String TEXT_PLAIN_VALUE = "text/plain";
  public static final String TEXT_HTML_VALUE = "text/html";
  public static final String TEXT_EVENT_STREAM_VALUE = "text/event-stream";

  private StandardMediaTypeConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }
}
