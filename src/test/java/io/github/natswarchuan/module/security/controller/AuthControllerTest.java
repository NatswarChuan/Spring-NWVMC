package io.github.natswarchuan.module.security.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.security.service.JwtTokenService;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying Secure-by-Default gating and JWT minting behavior in {@link AuthController}.
 *
 * @author NatswarChuan
 * @version 0.0.2
 * @since 2026-11-15
 */
class AuthControllerTest {

  private JwtTokenService jwtTokenService;

  @BeforeEach
  void setUp() {
    jwtTokenService = mock(JwtTokenService.class);
  }

  @Test
  @DisplayName("Should reject demo token request with opaque 404 when endpoint is disabled by default")
  void shouldThrowOpaqueNotFoundWhenDemoEndpointDisabled() {
    final ControllerToApiProperties defaultProps = new ControllerToApiProperties();
    final AuthController controller = new AuthController(jwtTokenService, defaultProps);

    assertThatThrownBy(() -> controller.generateAuthToken("admin", "ROLE_ADMIN"))
        .isInstanceOf(BaseBusinessException.class)
        .satisfies(
            ex -> {
              final BaseBusinessException biz = (BaseBusinessException) ex;
              assertThat(biz.getHttpStatus()).isEqualTo(StandardHttpStatus.NOT_FOUND);
              assertThat(biz.getErrorCode()).isEqualTo(I18nContextConstant.KEY_ERR_CONTAINER_404);
            });
    verifyNoInteractions(jwtTokenService);
  }

  @Test
  @DisplayName("Should mint signed JWT response when demo token endpoint is explicitly enabled")
  void shouldGenerateTokenWhenEnabled() {
    final ControllerToApiProperties enabledProps = new ControllerToApiProperties();
    enabledProps.getStudio().setDemoTokenEndpointEnabled(true);
    when(jwtTokenService.generateToken(eq("admin"), org.mockito.ArgumentMatchers.anyString(), anySet()))
        .thenReturn("signed.jwt.token");

    final AuthController controller = new AuthController(jwtTokenService, enabledProps);
    final ApiResponse<Map<String, String>> response =
        controller.generateAuthToken("admin", "ROLE_ADMIN");

    assertThat(response.isSuccess()).isTrue();
    assertThat(response.getData().get(CommonConstant.STR_TOKEN)).isEqualTo("signed.jwt.token");
    assertThat(response.getData().get(CommonConstant.STR_USERNAME)).isEqualTo("admin");
    assertThat(response.getData().get(CommonConstant.STR_ROLE)).isEqualTo("ROLE_ADMIN");
    verify(jwtTokenService)
        .generateToken(eq("admin"), org.mockito.ArgumentMatchers.anyString(), anySet());
  }
}
