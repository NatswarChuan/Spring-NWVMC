package io.github.natswarchuan.common.constant;

/**
 * Standardized HTTP header name constants used across trace correlation, authentication, and localization.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
public final class HttpHeaderConstant {

  private HttpHeaderConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Custom HTTP header carrying the unique request correlation trace identifier (UUIDv7). */
  public static final String HEADER_TRACE_ID = "X-Request-ID";

  /** Standard W3C TraceContext traceparent header (version-traceid-spanid-flags). */
  public static final String HEADER_W3C_TRACEPARENT = "traceparent";

  /** Standard W3C TraceContext tracestate header. */
  public static final String HEADER_W3C_TRACESTATE = "tracestate";

  /** Current active span identifier header. */
  public static final String HEADER_SPAN_ID = "X-Span-ID";

  /** Parent span identifier header. */
  public static final String HEADER_PARENT_SPAN_ID = "X-Parent-Span-ID";

  /** Standard HTTP Authorization header carrying bearer credentials. */
  public static final String HEADER_AUTHORIZATION = "Authorization";

  /** Standard Content-Type header identifying the MIME type of the HTTP payload. */
  public static final String HEADER_CONTENT_TYPE = "Content-Type";

  /** Standard Accept header specifying acceptable response media types. */
  public static final String HEADER_ACCEPT = "Accept";

  /** Standard Accept-Language header indicating the client preferred locales. */
  public static final String HEADER_ACCEPT_LANGUAGE = "Accept-Language";

  /** Custom HTTP request header for explicit language/locale selection (fallback or override). */
  public static final String HEADER_CUSTOM_LANGUAGE = "X-Language";

  /** Custom HTTP request header for explicit timezone selection (e.g., "Asia/Ho_Chi_Minh", "+07:00", "America/New_York"). */
  public static final String HEADER_TIMEZONE = "X-Timezone";

  /** Alternative standard timezone request header (RFC 8941). */
  public static final String HEADER_TIME_ZONE = "Time-Zone";

  /** Standard X-Forwarded-For header containing client IP address when proxied. */
  public static final String HEADER_FORWARDED_FOR = "X-Forwarded-For";

  /** Standard X-Forwarded-Proto header indicating original client protocol (http vs https). */
  public static final String HEADER_FORWARDED_PROTO = "X-Forwarded-Proto";

  /** Lowercase HTTPS URI scheme token. */
  public static final String SCHEME_HTTPS = "https";

  /** Servlet request method name resolving URI scheme reflectively. */
  public static final String METHOD_GET_SCHEME = "getScheme";

  /** Standard User-Agent header describing the requesting client application. */
  public static final String HEADER_USER_AGENT = "User-Agent";

  /** Standard RFC/enterprise idempotency request header. */
  public static final String HEADER_IDEMPOTENCY_KEY = "Idempotency-Key";

  /** Custom prefixed idempotency request header supported by SPA clients. */
  public static final String HEADER_X_IDEMPOTENCY_KEY = "X-Idempotency-Key";

  /** Multi-tenant identifier header propagated by client applications. */
  public static final String HEADER_TENANT_ID = "X-Tenant-ID";

  /** Standard HTTP Origin header sent on CORS and browser fetch requests. */
  public static final String HEADER_ORIGIN = "Origin";

  /** Standard XMLHttpRequest/AJAX identification header. */
  public static final String HEADER_REQUESTED_WITH = "X-Requested-With";
}
