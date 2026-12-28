package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import java.util.Objects;
import org.slf4j.MDC;

/**
 * Stateless utility for W3C TraceContext formatting and hexadecimal token validation.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public final class W3cTraceContextUtil {

  private W3cTraceContextUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Validates that a token has exact expected length and contains only lowercase hexadecimal
   * digits.
   *
   * @param token candidate hexadecimal token
   * @param expectedLength required character length
   * @return {@code true} when token matches lowercase hexadecimal constraints
   */
  public static boolean isValidLowercaseHex(final String token, final int expectedLength) {
    if (Objects.isNull(token)) {
      return false;
    }
    if (token.length() != expectedLength) {
      return false;
    }
    return CommonConstant.HEX_LOWERCASE_PATTERN.matcher(token).matches();
  }

  /**
   * Formats a W3C {@code traceparent} header string from SLF4J MDC {@code traceId} and {@code
   * spanId} entries if present.
   *
   * @return formatted W3C {@code traceparent} header, or {@code null} if traceId is absent
   */
  public static String buildTraceparentFromMdc() {
    final String existing = MDC.get(HttpHeaderConstant.HEADER_W3C_TRACEPARENT);
    if (isValidTraceparentFormat(existing)) {
      return existing;
    }
    final String rawTraceId = MDC.get(CommonConstant.KEY_TRACE_ID);
    if (Objects.isNull(rawTraceId)) {
      return null;
    }
    final String normalizedTraceId = normalizeTo32Hex(rawTraceId);
    if (Objects.isNull(normalizedTraceId)) {
      return null;
    }
    final String spanId = resolveOrGenerate16HexSpanId(MDC.get(CommonConstant.KEY_SPAN_ID));
    return CommonConstant.DEFAULT_W3C_VERSION
        + CommonConstant.HYPHEN_SEPARATOR
        + normalizedTraceId
        + CommonConstant.HYPHEN_SEPARATOR
        + spanId
        + CommonConstant.HYPHEN_SEPARATOR
        + CommonConstant.DEFAULT_W3C_FLAGS;
  }

  /**
   * Validates full W3C {@code traceparent} compliance including version, hex encoding, and
   * non-zero checks.
   *
   * @param traceparent raw header string
   * @return {@code true} if strictly compliant
   */
  public static boolean isValidTraceparentFormat(final String traceparent) {
    if (Objects.isNull(traceparent)) {
      return false;
    }
    final String[] parts = traceparent.trim().split(CommonConstant.HYPHEN_SEPARATOR);
    if (parts.length != CommonConstant.W3C_TRACEPARENT_PART_COUNT) {
      return false;
    }
    if (!CommonConstant.DEFAULT_W3C_VERSION.equals(parts[CommonConstant.ZERO])) {
      return false;
    }
    if (!isValidHexSegment(
        parts[CommonConstant.ONE],
        CommonConstant.W3C_TRACE_ID_LENGTH,
        CommonConstant.ALL_ZEROS_32)) {
      return false;
    }
    if (!isValidHexSegment(
        parts[CommonConstant.TWO],
        CommonConstant.W3C_SPAN_ID_LENGTH,
        CommonConstant.ALL_ZEROS_16)) {
      return false;
    }
    return isValidLowercaseHex(parts[CommonConstant.THREE], CommonConstant.W3C_FLAGS_LENGTH);
  }

  /**
   * Validates length, lowercase hex digits, and rejects all-zero sentinel strings.
   *
   * @param segment hex token segment
   * @param expectedLength required character length
   * @param allZeroSentinel disallowed all-zero sentinel string
   * @return {@code true} when segment is valid and non-zero
   */
  public static boolean isValidHexSegment(
      final String segment, final int expectedLength, final String allZeroSentinel) {
    if (!isValidLowercaseHex(segment, expectedLength)) {
      return false;
    }
    return !Objects.equals(allZeroSentinel, segment);
  }

  /**
   * Normalizes a UUID string or hex identifier into a 32-char lowercase hex trace ID.
   *
   * @param rawTraceId incoming trace identifier
   * @return 32-char lowercase hex string or freshly synthesized UUIDv7 hex
   */
  public static String normalizeTo32Hex(final String rawTraceId) {
    final String compact =
        rawTraceId.trim().replace(CommonConstant.HYPHEN_SEPARATOR, CommonConstant.EMPTY_STRING).toLowerCase(java.util.Locale.ROOT);
    if (isValidHexSegment(
        compact, CommonConstant.W3C_TRACE_ID_LENGTH, CommonConstant.ALL_ZEROS_32)) {
      return compact;
    }
    return UuidUtil.generateUuidV7String()
        .replace(CommonConstant.HYPHEN_SEPARATOR, CommonConstant.EMPTY_STRING);
  }

  /**
   * Resolves a valid 16-char lowercase hex span ID from candidate or generates a fresh slice.
   *
   * @param rawSpanId optional MDC span ID
   * @return non-zero 16-char lowercase hex span ID
   */
  public static String resolveOrGenerate16HexSpanId(final String rawSpanId) {
    if (Objects.isNull(rawSpanId)) {
      return generate16HexSpanId();
    }
    final String trimmed = rawSpanId.trim().toLowerCase(java.util.Locale.ROOT);
    if (isValidHexSegment(
        trimmed, CommonConstant.W3C_SPAN_ID_LENGTH, CommonConstant.ALL_ZEROS_16)) {
      return trimmed;
    }
    return generate16HexSpanId();
  }

  /**
   * Generates a fresh 16-character lowercase hex span identifier backed by UUIDv7.
   *
   * @return 16-char lowercase hex span ID
   */
  public static String generate16HexSpanId() {
    return UuidUtil.generateUuidV7String()
        .replace(CommonConstant.HYPHEN_SEPARATOR, CommonConstant.EMPTY_STRING)
        .substring(CommonConstant.ZERO, CommonConstant.W3C_SPAN_ID_LENGTH);
  }
}
