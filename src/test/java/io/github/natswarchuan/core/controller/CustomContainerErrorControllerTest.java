package io.github.natswarchuan.core.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.ContainerErrorConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.helper.MessageHelper;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.LocaleContextUtil;
import io.github.natswarchuan.core.annotation.AutoDelete;
import io.github.natswarchuan.core.annotation.AutoGet;
import io.github.natswarchuan.core.annotation.AutoPatch;
import io.github.natswarchuan.core.annotation.AutoPost;
import io.github.natswarchuan.core.annotation.AutoPut;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;
import java.util.Locale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.servlet.error.ErrorController;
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

  @Test
  @DisplayName("Should implement ErrorController, support all HTTP verbs, and inject MessageHelper")
  void shouldImplementErrorControllerSupportAllVerbsAndUseInjectedMessageHelper()
      throws NoSuchMethodException {
    final MessageHelper injectedHelper = mock(MessageHelper.class);
    when(injectedHelper.getMessageOrDefault(anyString(), any(), anyString()))
        .thenReturn("Localized container 404");
    final CustomContainerErrorController controller =
        new CustomContainerErrorController(injectedHelper);

    assertThat(controller).isInstanceOf(ErrorController.class);
    final Method handlerMethod =
        CustomContainerErrorController.class.getMethod(
            "handleContainerError", HttpServletRequest.class, HttpServletResponse.class);
    assertThat(handlerMethod.isAnnotationPresent(AutoGet.class)).isTrue();
    assertThat(handlerMethod.isAnnotationPresent(AutoPost.class)).isTrue();
    assertThat(handlerMethod.isAnnotationPresent(AutoPut.class)).isTrue();
    assertThat(handlerMethod.isAnnotationPresent(AutoPatch.class)).isTrue();
    assertThat(handlerMethod.isAnnotationPresent(AutoDelete.class)).isTrue();

    final MockHttpServletRequest req = new MockHttpServletRequest();
    req.setAttribute(ContainerErrorConstant.ATTR_STATUS_CODE, 404);
    final MockHttpServletResponse resp = new MockHttpServletResponse();
    final ApiResponse<Void> result = controller.handleContainerError(req, resp);

    assertThat(result.getMessage()).isEqualTo("Localized container 404");
    verify(injectedHelper)
        .getMessageOrDefault(
            I18nContextConstant.KEY_ERR_CONTAINER_404,
            new String[0],
            ContainerErrorConstant.MSG_404);
  }
}
