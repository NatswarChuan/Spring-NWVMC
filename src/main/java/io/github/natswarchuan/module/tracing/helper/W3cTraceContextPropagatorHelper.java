package io.github.natswarchuan.module.tracing.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.UuidUtil;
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

  private static final String ALL_ZEROS_32 = "00000000000000000000000000000000";
  private static final String ALL_ZEROS_16 = "0000000000000000";

  /**
   * Parses an incoming W3C traceparent header or synthesizes a fresh compliant context.
   *
   * @param incomingTraceparent raw traceparent header value
   * @param incomingTracestate raw tracestate header value
   * @param incomingRequestId optional legacy X-Request-ID
   * @return structured {@link W3cTraceContextDto}
   */
  public W3cTraceContextDto parseOrGenerateContext(
      final String incomingTraceparent,
      final String incomingTracestate,
      final String incomingRequestId) {
    if (isValidW3cTraceparent(incomingTraceparent)) {
      return parseValidTraceparent(incomingTraceparent, incomingTracestate);
    }

    return generateFreshContext(incomingRequestId, incomingTracestate);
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
        .parentSpanId(ALL_ZEROS_16)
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
    if (Objects.isNull(traceparent)) {
      return false;
    }

    final String trimmed = traceparent.trim();
    final String[] parts = trimmed.split(CommonConstant.HYPHEN_SEPARATOR);
    if (parts.length != 4) {
      return false;
    }

    if (!CommonConstant.DEFAULT_W3C_VERSION.equals(parts[0])) {
      return false;
    }

    if (parts[1].length() != 32) {
      return false;
    }

    if (ALL_ZEROS_32.equals(parts[1])) {
      return false;
    }

    if (parts[2].length() != 16) {
      return false;
    }

    if (ALL_ZEROS_16.equals(parts[2])) {
      return false;
    }

    if (parts[3].length() != 2) {
      return false;
    }

    return true;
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

  /**
   * Resolves or converts an incoming request ID into a 32-hex trace ID.
   *
   * @param incomingRequestId optional incoming request ID
   * @return 32-hex trace ID string
   */
  public String resolveTraceId(final String incomingRequestId) {
    if (Objects.nonNull(incomingRequestId)) {
      final String sanitized = incomingRequestId.trim().replace(CommonConstant.HYPHEN_SEPARATOR, CommonConstant.EMPTY_STRING);
      if (sanitized.length() == 32) {
        return sanitized.toLowerCase();
      }
    }
    return generate32HexTraceId();
  }
}

