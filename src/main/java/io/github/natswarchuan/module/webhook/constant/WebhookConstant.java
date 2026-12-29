package io.github.natswarchuan.module.webhook.constant;

/**
 * Constants for the Declarative Outbound Webhook Subsystem.
 * Contains endpoint names, header keys, event actions, and log messages.
 *
 * @author NatswarChuan
 */
public final class WebhookConstant {

  private WebhookConstant() {
    throw new UnsupportedOperationException(
        io.github.natswarchuan.common.constant.CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * HTTP header carrying the HMAC-SHA256 signature.
   */
  public static final String HEADER_WEBHOOK_SIGNATURE = "X-Webhook-Signature";

  /**
   * HTTP header carrying the timestamp of the event dispatch.
   */
  public static final String HEADER_WEBHOOK_TIMESTAMP = "X-Webhook-Timestamp";

  /**
   * HTTP header carrying the event type identifier.
   */
  public static final String HEADER_WEBHOOK_EVENT = "X-Webhook-Event";

  /**
   * HTTP header carrying the unique webhook delivery ID.
   */
  public static final String HEADER_WEBHOOK_DELIVERY_ID = "X-Webhook-Delivery-Id";

  /**
   * Event action for entity creation.
   */
  public static final String EVENT_ACTION_CREATED = "CREATED";

  /**
   * Event action for entity update.
   */
  public static final String EVENT_ACTION_UPDATED = "UPDATED";

  /**
   * Event action for entity deletion.
   */
  public static final String EVENT_ACTION_DELETED = "DELETED";

  /**
   * Event action for state machine transition.
   */
  public static final String EVENT_ACTION_STATE_CHANGED = "STATE_CHANGED";

  /**
   * HMAC algorithm used for signing webhook payloads.
   */
  public static final String HMAC_SHA256_ALGORITHM = "HmacSHA256";

  /**
   * Signature prefix for HMAC-SHA256 headers.
   */
  public static final String SIGNATURE_PREFIX = "sha256=";

  /**
   * Default timeout in milliseconds for webhook HTTP POST calls.
   */
  public static final int DEFAULT_WEBHOOK_TIMEOUT_MS = 5000;

  /**
   * Maximum retry attempts for failed webhook deliveries.
   */
  public static final int MAX_DELIVERY_RETRY_COUNT = 3;

  /**
   * Error message when secret key is empty or null.
   */
  public static final String ERR_EMPTY_SECRET_KEY = "error.webhook.empty_secret_key";

  /**
   * Error message when webhook endpoint URL is invalid or malformed.
   */
  public static final String ERR_INVALID_ENDPOINT_URL = "error.webhook.invalid_endpoint_url";

  /**
   * Error message when webhook delivery fails after max retries.
   */
  public static final String ERR_WEBHOOK_DELIVERY_FAILED = "error.webhook.delivery_failed";

  /**
   * Status indicating a successful webhook delivery.
   */
  public static final String DELIVERY_STATUS_SUCCESS = "SUCCESS";

  /**
   * Status indicating a failed webhook delivery.
   */
  public static final String DELIVERY_STATUS_FAILED = "FAILED";

  /**
   * Status indicating a retrying webhook delivery.
   */
  public static final String DELIVERY_STATUS_RETRYING = "RETRYING";

  /**
   * Log message on dispatch start.
   */
  public static final String LOG_DISPATCH_START = "Starting webhook dispatch for event: {} to destination: {}";

  /**
   * Log message on dispatch success.
   */
  public static final String LOG_DISPATCH_SUCCESS = "Finished webhook dispatch successfully. Delivery ID: {}, Status: {}";

  /**
   * Log message on dispatch failure.
   */
  public static final String LOG_DISPATCH_FAILURE = "Failed webhook dispatch to destination: {}, attempt: {} of {}";

  /**
   * Log message on HMAC signature calculation start.
   */
  public static final String LOG_SIGNATURE_START = "Starting HMAC signature computation for payload";

  /**
   * Log message on HMAC signature calculation finish.
   */
  public static final String LOG_SIGNATURE_FINISH = "Finished HMAC signature computation successfully";

  /** Allowed outbound webhook URI scheme HTTP. */
  public static final String SCHEME_HTTP = "http";

  /** Allowed outbound webhook URI scheme HTTPS. */
  public static final String SCHEME_HTTPS = "https";

  /** Restricted loopback hostname blocked by SSRF guard. */
  public static final String HOST_LOCALHOST = "localhost";

  /** Error message when SSRF guard blocks internal, loopback, or metadata targets. */
  public static final String ERR_SSRF_BLOCKED =
      "Blocked outbound webhook URL targeting private, loopback, or restricted network space";

  /** JSON Content-Type header value for outbound webhook deliveries. */
  public static final String MEDIA_TYPE_JSON_UTF8 = "application/json; charset=UTF-8";

  /** HTTP status code lower inclusive bound for successful webhook delivery. */
  public static final int HTTP_STATUS_SUCCESS_MIN = 200;

  /** HTTP status code upper inclusive bound for successful webhook delivery. */
  public static final int HTTP_STATUS_SUCCESS_MAX = 299;

  /** IPv6 byte count for ULA detection. */
  public static final int IPV6_BYTE_LENGTH = 16;

  /** Bitmask isolating top 7 bits of IPv6 ULA prefix fc00::/7. */
  public static final int IPV6_ULA_MASK = 0xFE;

  /** IPv6 ULA prefix byte value fc. */
  public static final int IPV6_ULA_PREFIX = 0xFC;

  /** IPv4 byte count for CGNAT detection. */
  public static final int IPV4_BYTE_LENGTH = 4;

  /** Unsigned byte bitmask for raw IP octet arithmetic. */
  public static final int BYTE_UNSIGNED_MASK = 0xFF;

  /** First octet of RFC 6598 Carrier-Grade NAT space (100.64.0.0/10). */
  public static final int CGNAT_FIRST_OCTET = 100;

  /** Bitmask isolating top 2 bits of RFC 6598 second octet. */
  public static final int CGNAT_SECOND_MASK = 0xC0;

  /** Masked second octet value for RFC 6598 (64). */
  public static final int CGNAT_SECOND_PREFIX = 64;

  /** Redirect disabled HTTP error code used in SSRF-safe transport telemetry. */
  public static final String LOG_WEBHOOK_DISPATCH_ERROR =
      "Webhook delivery failed cleanly without disrupting transaction: target={}, reason={}";

  /** Single space delimiter separating HTTP method and status code in delivery diagnostics. */
  public static final String SPACE_DELIMITER = " ";

  /** Colon-space delimiter separating SSRF error message prefix from target URI. */
  public static final String COLON_SPACE_DELIMITER = ": ";

  /** Restricted dot-localhost subdomain suffix blocked by SSRF guard. */
  public static final String HOST_DOT_LOCALHOST = ".localhost";

  /** Restricted mDNS/local hostname suffix blocked by SSRF guard. */
  public static final String HOST_DOT_LOCAL = ".local";

  /** Zero byte length of an IPv4-mapped IPv6 prefix (::ffff:0:0/96 has 10 leading zero bytes). */
  public static final int IPV6_MAPPED_ZERO_BYTES = 10;

  /** Index of first 0xFF byte in an IPv4-mapped IPv6 address (index 10). */
  public static final int IPV6_MAPPED_FF_ONE = 10;

  /** Index of second 0xFF byte in an IPv4-mapped IPv6 address (index 11). */
  public static final int IPV6_MAPPED_FF_TWO = 11;

  /** Starting byte offset of embedded 4-byte IPv4 address inside IPv4-mapped IPv6 (index 12). */
  public static final int IPV6_MAPPED_IPV4_OFFSET = 12;

  /** Payload map key recording entity UUID when {@code includeFullPayload=false}. */
  public static final String KEY_ENTITY_ID = "entityId";

  /** Payload map key recording simple entity name when {@code includeFullPayload=false}. */
  public static final String KEY_ENTITY_NAME = "entityName";

  /** Payload map key recording lifecycle action when {@code includeFullPayload=false}. */
  public static final String KEY_EVENT_ACTION = "eventAction";

  /** Payload map key recording ISO-8601 timestamp when {@code includeFullPayload=false}. */
  public static final String KEY_TIMESTAMP = "timestamp";

  /** Standard JSSE endpoint identification algorithm enforcing TLS hostname verification. */
  public static final String TLS_ENDPOINT_IDENTIFICATION_HTTPS = "HTTPS";

  /** Default TCP port for HTTPS webhook targets. */
  public static final int DEFAULT_HTTPS_PORT = 443;

  /** Default TCP port for HTTP webhook targets. */
  public static final int DEFAULT_HTTP_PORT = 80;

  /** HTTP/1.1 POST request-line prefix. */
  public static final String HTTP11_POST_PREFIX = "POST ";

  /** HTTP/1.1 protocol suffix terminating request lines. */
  public static final String HTTP11_SUFFIX = " HTTP/1.1\r\n";

  /** HTTP/1.1 Host header prefix. */
  public static final String HTTP_HEADER_HOST = "Host: ";

  /** HTTP/1.1 Connection close header line eliminating pooled socket reuse across IPs. */
  public static final String HTTP_HEADER_CONNECTION_CLOSE = "Connection: close\r\n";

  /** HTTP/1.1 Content-Length header prefix. */
  public static final String HTTP_HEADER_CONTENT_LENGTH = "Content-Length: ";

  /** HTTP header name-value separator. */
  public static final String HTTP_HEADER_KV_SEP = ": ";

  /** Standard HTTP CRLF line terminator. */
  public static final String CRLF = "\r\n";

  /** Regex matching whitespace tokens in HTTP status lines. */
  public static final String REGEX_WHITESPACE = "\\s+";

  /** Diagnostic error when remote webhook endpoint closes socket without status line. */
  public static final String ERR_EMPTY_HTTP_STATUS = "Empty HTTP response status line";

  /** Diagnostic error when remote webhook endpoint sends malformed HTTP status line. */
  public static final String ERR_MALFORMED_HTTP_STATUS = "Malformed HTTP status line: ";

  /** Maximum bytes read for an HTTP webhook response status line (slowloris defense). */
  public static final int MAX_STATUS_LINE_BYTES = 8192;

  /** Regex matching raw IPv4 dotted-quad literal hostnames (SNI omitted). */
  public static final String REGEX_IPV4_LITERAL = "^[0-9.]+$";

  /** Bracket prefix identifying raw IPv6 literal hostnames (SNI omitted). */
  public static final String IPV6_BRACKET_PREFIX = "[";

  /** Diagnostic field label for request target CRLF rejection. */
  public static final String FIELD_TARGET = "target";

  /** Diagnostic field label for Host header CRLF rejection. */
  public static final String FIELD_HOST = "host";

  /** Diagnostic field label for signature header name CRLF rejection. */
  public static final String FIELD_SECRET_HEADER = "secretHeader";

  /** Diagnostic field label for signature value CRLF rejection. */
  public static final String FIELD_SIGNATURE = "signature";

  /** Diagnostic field label for event action CRLF rejection. */
  public static final String FIELD_EVENT_ACTION = "eventAction";

  /** Diagnostic field label for delivery ID CRLF rejection. */
  public static final String FIELD_DELIVERY_ID = "deliveryId";

  /** Diagnostic field label for timestamp header CRLF rejection. */
  public static final String FIELD_TIMESTAMP = "timestamp";

  /** First octet threshold for RFC 1112 / 6890 IPv4 reserved block ({@code 240.0.0.0/4}). */
  public static final int IPV4_RESERVED_FIRST_OCTET = 240;

  /** First octet of RFC 2544 benchmarking block ({@code 198.18.0.0/15}). */
  public static final int IPV4_BENCHMARK_FIRST_OCTET = 198;

  /** Bitmask isolating top 7 bits of RFC 2544 second octet. */
  public static final int IPV4_BENCHMARK_SECOND_MASK = 0xFE;

  /** Masked second octet value for RFC 2544 ({@code 18}). */
  public static final int IPV4_BENCHMARK_SECOND_PREFIX = 18;

  /** First octet of RFC 6890 IETF protocol assignments ({@code 192.0.0.0/24}). */
  public static final int IPV4_IETF_FIRST_OCTET = 192;

  /** Byte 0 of IPv6 NAT64 well-known prefix ({@code 64:ff9b::/96}). */
  public static final int IPV6_NAT64_B0 = 0x00;

  /** Byte 1 of IPv6 NAT64 well-known prefix. */
  public static final int IPV6_NAT64_B1 = 0x64;

  /** Byte 2 of IPv6 NAT64 well-known prefix. */
  public static final int IPV6_NAT64_B2 = 0xFF;

  /** Byte 3 of IPv6 NAT64 well-known prefix. */
  public static final int IPV6_NAT64_B3 = 0x9B;

  /** IPv6 byte index 4 ({@code 64:ff9b:1::/48} local-use NAT64 high byte). */
  public static final int IPV6_BYTE_FOUR = 4;

  /** IPv6 byte index 5 ({@code 64:ff9b:1::/48} local-use NAT64 low byte). */
  public static final int IPV6_BYTE_FIVE = 5;

  /** Number of leading zero bytes in deprecated IPv4-compatible IPv6 ({@code ::/96}). */
  public static final int IPV6_COMPAT_ZERO_BYTES = 12;

  /** Leading byte of 6to4/Teredo/documentation IPv6 prefixes ({@code 0x20}). */
  public static final int IPV6_GLOBAL_LEAD_BYTE = 0x20;

  /** Second byte of 6to4 transition prefix ({@code 2002::/16}). */
  public static final int IPV6_6TO4_B1 = 0x02;

  /** Second byte of Teredo/documentation IPv6 prefix ({@code 2001::}). */
  public static final int IPV6_2001_B1 = 0x01;

  /** Third byte of RFC 3849 IPv6 documentation prefix ({@code 2001:db8::/32}). */
  public static final int IPV6_DOC_B2 = 0x0D;

  /** Fourth byte of RFC 3849 IPv6 documentation prefix. */
  public static final int IPV6_DOC_B3 = 0xB8;

  /** Restricted {@code .internal} private DNS suffix blocked by SSRF guard. */
  public static final String HOST_DOT_INTERNAL = ".internal";

  /** Actionable developer hint appended to SSRF errors. */
  public static final String ERR_SSRF_DEV_HINT =
      " (for local testing only, set app.framework.webhook.allow-loopback=true)";

  /** Maximum concurrent outbound webhook deliveries on virtual threads. */
  public static final int MAX_CONCURRENT_WEBHOOK_DISPATCHES = 64;

  /** Maximum number of registered webhook subscriptions held in memory. */
  public static final int MAX_SUBSCRIPTIONS = 1000;

  /** Maximum seconds waiting for a concurrent webhook dispatch permit. */
  public static final long PERMIT_TIMEOUT_SECONDS = 5L;

  /** Default maximum clock drift in seconds for timestamp-bound webhook HMAC checks. */
  public static final long DEFAULT_TIMESTAMP_SKEW_SECONDS = 300L;

  /** Diagnostic error emitted when webhook subscription registry reaches capacity. */
  public static final String ERR_WEBHOOK_REGISTRY_FULL =
      "Maximum webhook subscription limit reached";

  /** Diagnostic error emitted when webhook dispatch semaphore times out. */
  public static final String ERR_WEBHOOK_PERMIT_TIMEOUT =
      "Timed out waiting for webhook dispatch capacity";
}

