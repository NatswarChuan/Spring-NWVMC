package io.github.natswarchuan.core.controller;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.ContainerErrorConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.LocaleContextUtil;
import java.util.Locale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * Unit tests verifying {@link CustomContainerErrorController} standardized container error payloads
 * and multilingual localization.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
class CustomContainerErrorControllerTest {

  @AfterEach
  void tearDown() {
    LocaleContextUtil.clearLocale();
  }

  @Test
  @DisplayName("Should localize container 404 and 405 errors according to bound Locale")
  void shouldLocalizeContainerErrors() {
    final CustomContainerErrorController controller = new CustomContainerErrorController();
    final MockHttpServletRequest req404 = new MockHttpServletRequest();
    req404.setAttribute(ContainerErrorConstant.ATTR_STATUS_CODE, 404);
    final MockHttpServletResponse resp = new MockHttpServletResponse();

    final ApiResponse<Void> enResp = controller.handleContainerError(req404, resp);
    assertThat(resp.getStatus()).isEqualTo(404);
    assertThat(enResp.isSuccess()).isFalse();
    assertThat(enResp.getMessage()).isEqualTo(ContainerErrorConstant.MSG_404);

    LocaleContextUtil.setLocale(Locale.forLanguageTag("vi"));
    final MockHttpServletResponse viHttpResp = new MockHttpServletResponse();
    final ApiResponse<Void> viResp = controller.handleContainerError(req404, viHttpResp);
    assertThat(viHttpResp.getStatus()).isEqualTo(404);
    assertThat(viResp.getMessage()).contains("không tồn tại");
    assertThat(viResp.getTraceId()).isNotBlank();
  }

  @Test
  @DisplayName("Should map 400, 405, 413, 431, and fallback 500 error responses cleanly")
  void shouldMapAllContainerStatusCodes() {
    final CustomContainerErrorController controller = new CustomContainerErrorController();
    final int[] codes = {400, 405, 413, 431, 500};
    for (final int code : codes) {
      final MockHttpServletRequest req = new MockHttpServletRequest();
      req.setAttribute(ContainerErrorConstant.ATTR_STATUS_CODE, code);
      final MockHttpServletResponse httpResp = new MockHttpServletResponse();
      final ApiResponse<Void> apiResponse = controller.handleContainerError(req, httpResp);
      assertThat(httpResp.getStatus()).isEqualTo(code);
      assertThat(apiResponse.getMessage()).isNotBlank();
    }
  }
}
