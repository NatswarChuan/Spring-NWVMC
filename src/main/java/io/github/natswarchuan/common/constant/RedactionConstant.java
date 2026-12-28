package io.github.natswarchuan.common.constant;

import java.util.regex.Pattern;

/**
 * Constants defining regular expressions and replacement markers for redacting Bearer tokens,
 * compact JWTs, signed cloud URL parameters, and secret key-value pairs in log streams.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class RedactionConstant {

  private RedactionConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Compiled pattern matching HTTP Bearer authorization credentials. */
  public static final Pattern BEARER_PATTERN =
      Pattern.compile("(?i)(Bearer\\s+)[A-Za-z0-9\\-._~+/]+=*");

  /** Compiled pattern matching three-segment compact JWT strings. */
  public static final Pattern JWT_PATTERN =
      Pattern.compile("eyJ[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}");

  /** Compiled pattern matching presigned cloud query parameters and handshake tokens. */
  public static final Pattern SIGNED_QUERY_PATTERN =
      Pattern.compile(
          "(?i)(X-Amz-Signature|X-Amz-Credential|X-Amz-Security-Token|token)=([^&\\s]+)");

  /** Compiled pattern matching secret/password/token key-value pairs in structured logs. */
  public static final Pattern SECRET_PAIR_PATTERN =
      Pattern.compile(
          "(?i)(\"?(?:password|secret|jwtSecret|clientSecret|apiKey|accessToken|refreshToken)\"?\\s*[:=]\\s*\"?)([^\"\\s,&}]+)");

  /** Replacement preserving the matching prefix while masking its credential value. */
  public static final String REDACTED_REPLACEMENT = "$1***REDACTED***";

  /** Standalone mask token replacing compact JWT strings. */
  public static final String REDACTED_TOKEN = "***REDACTED***";
}
