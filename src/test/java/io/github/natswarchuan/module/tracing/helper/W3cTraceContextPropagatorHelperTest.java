package io.github.natswarchuan.module.tracing.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.common.util.W3cTraceContextUtil;
import io.github.natswarchuan.module.tracing.dto.W3cTraceContextDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

/**
 * Unit tests validating W3C TraceContext parsing, generation, format validation,
 * and distributed span propagation according to the W3C recommendation.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class W3cTraceContextPropagatorHelperTest {

  private W3cTraceContextPropagatorHelper helper;

  @org.junit.jupiter.api.BeforeEach
  public void setUp() {
    helper = new W3cTraceContextPropagatorHelper();
    MDC.clear();
  }

  @org.junit.jupiter.api.AfterEach
  public void tearDown() {
    MDC.clear();
  }

  @Test
  @DisplayName("Valid W3C traceparent header is parsed accurately with child span generated")
  public void testParseValidTraceparent() {
    final String incoming = "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01";
    final W3cTraceContextDto context = helper.parseOrGenerateContext(incoming, "vendor=test", null);

    assertThat(context.getVersion()).isEqualTo("00");
    assertThat(context.getTraceId()).isEqualTo("4bf92f3577b34da6a3ce929d0e0e4736");
    assertThat(context.getParentSpanId()).isEqualTo("00f067aa0ba902b7");
    assertThat(context.getSpanId()).isNotNull();
    assertThat(context.getSpanId()).hasSize(16);
    assertThat(context.getSpanId()).isNotEqualTo("00f067aa0ba902b7");
    assertThat(context.getTraceFlags()).isEqualTo("01");
    assertThat(context.getTracestate()).isEqualTo("vendor=test");

    final String outputHeader = context.toTraceparentHeader();
    assertThat(outputHeader).startsWith("00-4bf92f3577b34da6a3ce929d0e0e4736-");
    assertThat(outputHeader).endsWith("-01");
  }

  @Test
  @DisplayName("Missing traceparent header generates fresh compliant W3C context")
  public void testMissingTraceparentGeneratesFreshContext() {
    final W3cTraceContextDto context = helper.parseOrGenerateContext(null, null, null);

    assertThat(context.getVersion()).isEqualTo("00");
    assertThat(context.getTraceId()).hasSize(32);
    assertThat(context.getSpanId()).hasSize(16);
    assertThat(context.getTraceFlags()).isEqualTo("01");
    assertThat(context.getParentSpanId()).isEqualTo("0000000000000000");
  }

  @Test
  @DisplayName("Malformed traceparent header safely falls back to fresh context")
  public void testMalformedTraceparentFallsBack() {
    final String malformed = "invalid-trace-header-too-few-parts";
    final W3cTraceContextDto context = helper.parseOrGenerateContext(malformed, null, null);

    assertThat(context.getVersion()).isEqualTo("00");
    assertThat(context.getTraceId()).hasSize(32);
    assertThat(context.getSpanId()).hasSize(16);
    assertThat(context.getTraceFlags()).isEqualTo("01");
  }

  @Test
  @DisplayName("All-zeros trace ID or span ID is rejected per W3C specification")
  public void testAllZerosTraceparentIsRejected() {
    final String allZeros = "00-00000000000000000000000000000000-0000000000000000-01";
    final boolean isValid = helper.isValidW3cTraceparent(allZeros);
    assertThat(isValid).isFalse();

    final W3cTraceContextDto context = helper.parseOrGenerateContext(allZeros, null, null);
    assertThat(context.getTraceId()).isNotEqualTo("00000000000000000000000000000000");
  }

  @Test
  @DisplayName("Legacy 32-hex request ID is converted into trace ID if valid")
  public void testLegacyRequestIdConverted() {
    final String legacyRequestId = "e1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6";
    final W3cTraceContextDto context = helper.parseOrGenerateContext(null, null, legacyRequestId);

    assertThat(context.getTraceId()).isEqualTo("e1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c6");
    assertThat(context.getSpanId()).hasSize(16);
  }

  @Test
  @DisplayName("W3cTraceContextUtil builds valid traceparent directly from UUIDv7 MDC context")
  public void testBuildTraceparentFromMdcAndValidateFormat() {
    final String uuidV7 = UuidUtil.generateUuidV7().toString();
    MDC.put(CommonConstant.KEY_TRACE_ID, uuidV7);
    MDC.put(CommonConstant.KEY_SPAN_ID, "00f067aa0ba902b7");

    final String traceparent = W3cTraceContextUtil.buildTraceparentFromMdc();
    MDC.remove(CommonConstant.KEY_TRACE_ID);
    MDC.remove(CommonConstant.KEY_SPAN_ID);
    assertThat(traceparent).isNotBlank();
    assertThat(W3cTraceContextUtil.isValidTraceparentFormat(traceparent)).isTrue();
    assertThat(W3cTraceContextUtil.isValidTraceparentFormat("invalid-header")).isFalse();
  }
}

