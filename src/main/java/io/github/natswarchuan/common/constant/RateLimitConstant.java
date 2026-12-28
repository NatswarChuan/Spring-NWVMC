package io.github.natswarchuan.common.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining keys and parameters for the Rate Limiting subsystem.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class RateLimitConstant {

  private RateLimitConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Default requests per window when not specified. */
  public static final int DEFAULT_REQUESTS_PER_WINDOW = 60;

  /** Default time window duration in seconds. */
  public static final int DEFAULT_WINDOW_SECONDS = 60;

  /** Error code for HTTP 429 Too Many Requests. */
  public static final String ERR_RATE_LIMIT_EXCEEDED = "error.rate_limit.exceeded";

  /** Standard message for rate limit exhaustion. */
  public static final String MSG_RATE_LIMIT_EXCEEDED = "API rate limit exceeded. Please retry after the cooling window.";

  /** HTTP Header for remaining rate limit tokens. */
  public static final String HEADER_RATE_LIMIT_REMAINING = "X-RateLimit-Remaining";

  /** HTTP Header for rate limit window reset timestamp in seconds. */
  public static final String HEADER_RATE_LIMIT_RESET = "X-RateLimit-Reset";

  /** Log message on rate limit rejection. */
  public static final String LOG_RATE_LIMIT_EXCEEDED = "Rate limit rejected for clientKey={}, remaining=0, windowSeconds={}";

  /** Default partition fallback key. */
  public static final String DEFAULT_PARTITION_KEY = "anonymous-client";

  /** Partition key identifier for client IP (uppercase shorthand from annotation default). */
  public static final String PARTITION_IP = "IP";

  /** Partition key identifier for client IP. */
  public static final String PARTITION_CLIENT_IP = "clientIp";

  /** Partition key identifier for tenant. */
  public static final String PARTITION_TENANT = "tenant";

  /** Partition key identifier for authenticated user principal. */
  public static final String PARTITION_USER = "USER";

  /** Partition key identifier for explicit global shared bucket. */
  public static final String PARTITION_GLOBAL = "GLOBAL";

  /** RFC 6585 HTTP response header advising retry delay in seconds. */
  public static final String HEADER_RETRY_AFTER = "Retry-After";

  /** Zero remaining tokens header value emitted on HTTP 429 rejection. */
  public static final String ZERO_REMAINING = "0";

  /** Header key for forwarded IP address. */
  public static final String HEADER_X_FORWARDED_FOR = "X-Forwarded-For";

  /** Comma delimiter. */
  public static final String DELIMITER_COMMA = ",";

  /** Maximum bounded bucket entries held in memory for declarative rate limiting. */
  public static final long MAX_BUCKET_CACHE_ENTRIES = 100_000L;

  /** Expiration duration in minutes after last bucket access. */
  public static final long BUCKET_CACHE_EXPIRE_MINUTES = 60L;

  /** Milliseconds per second conversion factor. */
  public static final long MILLIS_PER_SECOND = 1000L;

  /** Nanoseconds per second conversion factor for monotonic window timing. */
  public static final long NANOS_PER_SECOND = 1_000_000_000L;

  /** Fallback address identifier when servlet remote address is unavailable. */
  public static final String UNKNOWN_REMOTE_ADDRESS = "unknown";

  /** Partition key prefix for authenticated user principal rate-limit buckets. */
  public static final String PARTITION_USER_PREFIX = "user:";

  /** Partition key prefix for API key rate-limit buckets. */
  public static final String PARTITION_API_KEY_PREFIX = "apikey:";

  /** Partition key prefix for IP-based rate-limit buckets. */
  public static final String PARTITION_IP_PREFIX = "ip:";

  /** Header name carrying API key credentials for rate-limit attribution. */
  public static final String HEADER_API_KEY = "X-API-Key";

  /** Expected dotted-quad segment count for literal IPv4 addresses. */
  public static final int IPV4_OCTET_COUNT = 4;

  /** Maximum allowed numeric value for a single IPv4 octet. */
  public static final int IPV4_MAX_OCTET = 255;

  /** Maximum number of hextet groups in an uncompressed literal IPv6 address. */
  public static final int IPV6_MAX_GROUPS = 8;

  /** Maximum hex character count inside one IPv6 hextet group. */
  public static final int IPV6_MAX_GROUP_LEN = 4;

  /** Literal dot separator character in IPv4 addresses. */
  public static final char IP_DOT_CHAR = '.';

  /** Literal colon separator character in IPv6 addresses. */
  public static final char IP_COLON_CHAR = ':';

  /** Zone index delimiter stripped before literal IPv6 validation. */
  public static final char IP_ZONE_PREFIX_CHAR = '%';

  /** Compressed zero-run token in literal IPv6 addresses. */
  public static final String IPV6_DOUBLE_COLON = "::";

  /** Opening bracket wrapping literal IPv6 addresses in HTTP headers. */
  public static final String IP_LEFT_BRACKET = "[";

  /** Closing bracket wrapping literal IPv6 addresses in HTTP headers. */
  public static final String IP_RIGHT_BRACKET = "]";

  /** ASCII digit lower bound. */
  public static final char ASCII_DIGIT_ZERO = '0';

  /** ASCII digit upper bound. */
  public static final char ASCII_DIGIT_NINE = '9';

  /** Lowercase ASCII hex letter lower bound. */
  public static final char ASCII_HEX_LOWER_A = 'a';

  /** Lowercase ASCII hex letter upper bound. */
  public static final char ASCII_HEX_LOWER_F = 'f';

  /** Uppercase ASCII hex letter lower bound. */
  public static final char ASCII_HEX_UPPER_A = 'A';

  /** Uppercase ASCII hex letter upper bound. */
  public static final char ASCII_HEX_UPPER_F = 'F';

  /** Sentinel return value indicating malformed IPv6 group syntax. */
  public static final int INVALID_IPV6_GROUP_COUNT = -1;
}

