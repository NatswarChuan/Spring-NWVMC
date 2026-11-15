package io.github.natswarchuan.common.constant;

/**
 * Pure Java HTTP method constants replacing host framework {@code HttpMethod}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class StandardHttpMethodConstant {

  public static final String GET = "GET";
  public static final String POST = "POST";
  public static final String PUT = "PUT";
  public static final String DELETE = "DELETE";
  public static final String PATCH = "PATCH";
  public static final String OPTIONS = "OPTIONS";
  public static final String HEAD = "HEAD";
  public static final String TRACE = "TRACE";

  private StandardHttpMethodConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }
}
