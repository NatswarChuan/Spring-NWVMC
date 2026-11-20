package io.github.natswarchuan.module.integration.helper;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.util.UuidUtil;
import io.github.natswarchuan.common.util.W3cTraceContextUtil;
import io.github.natswarchuan.module.integration.dto.ThirdPartyCallRequestDto;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

/**
 * Unit tests verifying outbound propagation of {@code X-Request-ID}, W3C {@code traceparent}, and
 * {@code tracestate} headers in {@link ThirdPartyRestClientHelper}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class ThirdPartyRestClientTraceHeaderTest {

  @AfterEach
  public void tearDown() {
    MDC.remove(CommonConstant.KEY_TRACE_ID);
    MDC.remove(CommonConstant.KEY_SPAN_ID);
    MDC.remove(HttpHeaderConstant.HEADER_W3C_TRACESTATE);
  }

  @Test
  @DisplayName("Should propagate X-Request-ID, valid W3C traceparent, and tracestate outbound headers")
  public void buildOutboundHeaders_PropagatesMdcW3cAndCorrelationHeaders() {
    final String traceId = UuidUtil.generateUuidV7().toString();
    MDC.put(CommonConstant.KEY_TRACE_ID, traceId);
    MDC.put(CommonConstant.KEY_SPAN_ID, "00f067aa0ba902b7");
    MDC.put(HttpHeaderConstant.HEADER_W3C_TRACESTATE, "vendor=nwvmc");

    final ThirdPartyRestClientHelper helper = new ThirdPartyRestClientHelper();
    final ThirdPartyCallRequestDto request =
        ThirdPartyCallRequestDto.builder()
            .serviceName("WebhookGateway")
            .targetUrl("https://api.partner.example/events")
            .httpMethod("POST")
            .headers(Map.of("X-Custom", "value-1"))
            .build();

    final Map<String, String> outboundHeaders = helper.buildOutboundHeaders(request);

    assertThat(outboundHeaders)
        .containsEntry(HttpHeaderConstant.HEADER_TRACE_ID, traceId)
        .containsEntry(HttpHeaderConstant.HEADER_W3C_TRACESTATE, "vendor=nwvmc")
        .containsEntry("X-Custom", "value-1");
    assertThat(outboundHeaders.get(HttpHeaderConstant.HEADER_W3C_TRACEPARENT)).isNotBlank();
    assertThat(
            W3cTraceContextUtil.isValidTraceparentFormat(
                outboundHeaders.get(HttpHeaderConstant.HEADER_W3C_TRACEPARENT)))
        .isTrue();
  }
}
