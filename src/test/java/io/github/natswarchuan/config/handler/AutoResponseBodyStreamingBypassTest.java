package io.github.natswarchuan.config.handler;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.util.DynamicResponseUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyOutcomeUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/**
 * Unit tests verifying {@code StreamingResponseBody} bypasses JSON return value interception and
 * response masking/projection pipelines.
 *
 * @author NatswarChuan
 * @version 0.1.8
 * @since 2026-12-29
 */
public class AutoResponseBodyStreamingBypassTest {

  @Test
  @DisplayName("DynamicResponseUtil detects StreamingResponseBody class and instance")
  public void testStreamingResponseBodyDetection() {
    final StreamingResponseBody body = out -> out.write(new byte[0]);
    assertThat(DynamicResponseUtil.isStreamingResponseBodyClass(StreamingResponseBody.class))
        .isTrue();
    assertThat(DynamicResponseUtil.isStreamingResponseBodyClass(body.getClass())).isTrue();
    assertThat(DynamicResponseUtil.isStreamingResponseBodyClass(String.class)).isFalse();
    assertThat(DynamicResponseUtil.isStreamingResponseBodyClass(null)).isFalse();
    assertThat(ControllerProxyOutcomeUtil.isStreamingResponse(body)).isTrue();
    assertThat(ControllerProxyOutcomeUtil.isStreamingResponse("plain")).isFalse();
  }

  @Test
  @DisplayName("AutoResponseBodyMethodReturnValueHandler declines StreamingResponseBody return type")
  public void testHandlerDeclinesStreamingReturnType() {
    final AutoResponseBodyMethodReturnValueHandler handler =
        new AutoResponseBodyMethodReturnValueHandler(new ObjectMapper());
    assertThat(handler.supportsReturnType(null)).isFalse();
    final org.springframework.core.MethodParameter param =
        org.mockito.Mockito.mock(org.springframework.core.MethodParameter.class);
    org.mockito.Mockito.doReturn(StreamingResponseBody.class).when(param).getParameterType();
    org.mockito.Mockito.doReturn(Object.class).when(param).getContainingClass();
    assertThat(handler.supportsReturnType(param)).isFalse();
  }
}
