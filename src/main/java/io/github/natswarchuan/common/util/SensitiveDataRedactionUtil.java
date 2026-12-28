package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.RedactionConstant;
import java.util.Objects;

/**
 * Pure stateless log-line redaction utility masking Bearer tokens, compact JWTs, signed cloud
 * query credentials, and secret key-value parameters prior to log output.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class SensitiveDataRedactionUtil {

  private SensitiveDataRedactionUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Redacts Bearer headers, compact JWTs, presigned URL tokens, and secret key-value pairs from a
   * raw log message string.
   *
   * @param rawMessage raw log line (may be {@code null})
   * @return redacted log line or empty string when {@code null}
   */
  public static String redactSensitiveTokens(final String rawMessage) {
    if (Objects.isNull(rawMessage)) {
      return CommonConstant.EMPTY_STRING;
    }
    if (rawMessage.isEmpty()) {
      return rawMessage;
    }
    String result =
        RedactionConstant.BEARER_PATTERN
            .matcher(rawMessage)
            .replaceAll(RedactionConstant.REDACTED_REPLACEMENT);
    result =
        RedactionConstant.JWT_PATTERN.matcher(result).replaceAll(RedactionConstant.REDACTED_TOKEN);
    result =
        RedactionConstant.SIGNED_QUERY_PATTERN
            .matcher(result)
            .replaceAll(RedactionConstant.REDACTED_REPLACEMENT);
    return RedactionConstant.SECRET_PAIR_PATTERN
        .matcher(result)
        .replaceAll(RedactionConstant.REDACTED_REPLACEMENT);
  }
}
