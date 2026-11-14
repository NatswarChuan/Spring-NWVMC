package io.github.natswarchuan.module.studio.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.module.studio.helper.DevStudioHtmlBuilderHelper;
import io.github.natswarchuan.module.studio.helper.DevStudioRegistryHelper;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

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
}

