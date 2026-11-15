package io.github.natswarchuan.module.studio.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.studio.helper.DevStudioHtmlBuilderHelper;
import io.github.natswarchuan.module.studio.helper.DevStudioRegistryHelper;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying DevStudioController functionality.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
class DevStudioControllerTest {

  private DevStudioHtmlBuilderHelper htmlBuilderHelper;
  private DevStudioRegistryHelper registryHelper;
  private DevStudioController controller;

  @BeforeEach
  void setUp() {
    htmlBuilderHelper = mock(DevStudioHtmlBuilderHelper.class);
    registryHelper = mock(DevStudioRegistryHelper.class);
    controller = new DevStudioController(htmlBuilderHelper, registryHelper);
  }

  @Test
  @DisplayName("Should return HTTP 200 with HTML content type")
  void shouldRenderDevStudio() {
    when(registryHelper.getRegisteredControllers()).thenReturn(Map.of("/api/v1/students", "Student"));
    when(htmlBuilderHelper.buildStudioHtml(anyMap())).thenReturn("<html>Studio Content</html>");

    final String response = controller.renderDevStudio();

    assertThat(response).isEqualTo("<html>Studio Content</html>");
    verify(registryHelper).getRegisteredControllers();
  }

  @Test
  @DisplayName("Should throw opaque 404 when Studio is disabled by default properties")
  void shouldRejectDisabledStudioWithOpaque404() {
    final ControllerToApiProperties defaultProps = new ControllerToApiProperties();
    final DevStudioController securedController =
        new DevStudioController(htmlBuilderHelper, registryHelper, defaultProps);

    assertThatThrownBy(securedController::renderDevStudio)
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex -> {
              final BaseBusinessException biz = (BaseBusinessException) ex;
              assertThat(biz.getHttpStatus()).isEqualTo(StandardHttpStatus.NOT_FOUND);
              assertThat(biz.getErrorCode()).isEqualTo(I18nContextConstant.KEY_ERR_CONTAINER_404);
            });
    verifyNoInteractions(htmlBuilderHelper);
  }

  @Test
  @DisplayName("Should render Studio HTML when app.framework.studio.enabled is true")
  void shouldRenderWhenExplicitlyEnabled() {
    final ControllerToApiProperties enabledProps = new ControllerToApiProperties();
    enabledProps.getStudio().setEnabled(true);
    when(registryHelper.getRegisteredControllers()).thenReturn(Map.of("/api/v1/orders", "Order"));
    when(htmlBuilderHelper.buildStudioHtml(anyMap())).thenReturn("<html>Enabled Studio</html>");

    final DevStudioController enabledController =
        new DevStudioController(htmlBuilderHelper, registryHelper, enabledProps);
    assertThat(enabledController.renderDevStudio()).isEqualTo("<html>Enabled Studio</html>");
  }
}

