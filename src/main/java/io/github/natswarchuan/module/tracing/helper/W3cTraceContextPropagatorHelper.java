package io.github.natswarchuan.module.tracing.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.common.util.W3cTraceContextUtil;
import io.github.natswarchuan.module.tracing.dto.W3cTraceContextDto;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper component parsing, validating, and generating W3C TraceContext headers
 * (RFC 9110 / W3C Trace Context spec) for cross-service distributed tracing.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@AutoComponent
@Slf4j
public final class W3cTraceContextPropagatorHelper {

  /** Parses an incoming W3C traceparent header after sanitizing CRLF control characters. */
  public W3cTraceContextDto parseOrGenerateContext(
      final String incomingTraceparent,
      final String incomingTracestate,
      final String incomingRequestId) {
    final String safeTracestate = sanitizeHeaderControlChars(incomingTracestate);
    if (isValidW3cTraceparent(incomingTraceparent)) {
      return parseValidTraceparent(incomingTraceparent, safeTracestate);
    }
    return generateFreshContext(incomingRequestId, safeTracestate);
  }

  /** Strips CR, LF, and control characters from inbound trace headers to stop log injection. */
  public String sanitizeHeaderControlChars(final String rawHeader) {
    if (Objects.isNull(rawHeader)) {
      return null;
    }
    final StringBuilder cleaned = new StringBuilder(rawHeader.length());
    for (int i = CommonConstant.ZERO; i < rawHeader.length(); i++) {
      final char ch = rawHeader.charAt(i);
      if (ch < CommonConstant.ASCII_PRINTABLE_MIN) {
        continue;
      }
      if (ch == CommonConstant.ASCII_DEL) {
        continue;
      }
      cleaned.append(ch);
    }
    if (rawHeader.length() > CommonConstant.MAX_TRACESTATE_LENGTH) {
      return sanitizeHeaderControlChars(
          rawHeader.substring(CommonConstant.ZERO, CommonConstant.MAX_TRACESTATE_LENGTH));
    }
    return cleaned.toString();
  }

  /**
   * Parses a verified valid W3C traceparent into context DTO, generating a fresh child span ID.
   *
   * @param traceparent valid traceparent header string
   * @param tracestate tracestate header string
   * @return structured context DTO
   */
  public W3cTraceContextDto parseValidTraceparent(
      final String traceparent,
      final String tracestate) {
    final String[] parts = traceparent.trim().split(CommonConstant.HYPHEN_SEPARATOR);
    final String version = parts[0];
    final String traceId = parts[1];
    final String parentSpanId = parts[2];
    final String traceFlags = parts[3];
    final String childSpanId = generate16HexSpanId();

    return W3cTraceContextDto.builder()
        .version(version)
        .traceId(traceId)
        .parentSpanId(parentSpanId)
        .spanId(childSpanId)
        .traceFlags(traceFlags)
        .rawTraceparent(traceparent)
        .tracestate(tracestate)
        .build();
  }

  /**
   * Synthesizes a fresh W3C TraceContext when incoming headers are absent or invalid.
   *
   * @param incomingRequestId optional legacy X-Request-ID
   * @param tracestate tracestate header string
   * @return structured context DTO
   */
  public W3cTraceContextDto generateFreshContext(
      final String incomingRequestId,
      final String tracestate) {
    final String traceId = resolveTraceId(incomingRequestId);
    final String spanId = generate16HexSpanId();

    return W3cTraceContextDto.builder()
        .version(CommonConstant.DEFAULT_W3C_VERSION)
        .traceId(traceId)
        .parentSpanId(CommonConstant.ALL_ZEROS_16)
        .spanId(spanId)
        .traceFlags(CommonConstant.DEFAULT_W3C_FLAGS)
        .rawTraceparent(CommonConstant.EMPTY_STRING)
        .tracestate(tracestate)
        .build();
  }

  /**
   * Validates whether a header string complies with standard W3C traceparent formatting.
   *
   * @param traceparent candidate header string
   * @return true if valid W3C format
   */
  public boolean isValidW3cTraceparent(final String traceparent) {
    return W3cTraceContextUtil.isValidTraceparentFormat(traceparent);
  }

  /**
   * Generates a 32-character hexadecimal trace identifier derived from UUIDv7.
   *
   * @return 32 lowercase hex characters
   */
  public String generate32HexTraceId() {
    return UuidUtil.generateUuidV7String().replace(CommonConstant.HYPHEN_SEPARATOR, CommonConstant.EMPTY_STRING);
  }

  /**
   * Generates a 16-character hexadecimal span identifier derived from UUIDv7 high bits.
   *
   * @return 16 lowercase hex characters
   */
  public String generate16HexSpanId() {
    final String raw = UuidUtil.generateUuidV7String().replace(CommonConstant.HYPHEN_SEPARATOR, CommonConstant.EMPTY_STRING);
    return raw.substring(0, 16);
  }

  /** Resolves or converts an incoming hex request ID into a 32-char lowercase hex trace ID. */
  public String resolveTraceId(final String incomingRequestId) {
    if (Objects.isNull(incomingRequestId)) {
      return generate32HexTraceId();
    }
    final String sanitized =
        incomingRequestId.trim().replace(CommonConstant.HYPHEN_SEPARATOR, CommonConstant.EMPTY_STRING);
    if (sanitized.length() != CommonConstant.W3C_TRACE_ID_HEX_LENGTH) {
      return generate32HexTraceId();
    }
    final String lower = sanitized.toLowerCase(java.util.Locale.ROOT);
    if (!isValidLowerHex32(lower)) {
      return generate32HexTraceId();
    }
    return lower;
  }

  /** Returns {@code true} only when {@code candidate} consists strictly of 32 lowercase hex chars. */
  public boolean isValidLowerHex32(final String candidate) {
    for (int i = CommonConstant.ZERO; i < candidate.length(); i++) {
      if (!isLowerHexChar(candidate.charAt(i))) {
        return false;
      }
    }
    return true;
  }

  /** Returns {@code true} when {@code ch} is an ASCII decimal digit or lowercase {@code a..f}. */
  public boolean isLowerHexChar(final char ch) {
    if (Character.isDigit(ch)) {
      return true;
    }
    if (ch < CommonConstant.HEX_CHAR_A) {
      return false;
    }
    return ch <= CommonConstant.HEX_CHAR_F;
  }
}

