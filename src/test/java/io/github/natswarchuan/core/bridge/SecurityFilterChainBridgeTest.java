package io.github.natswarchuan.core.bridge;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Unit tests verifying CORS configuration built reflectively by {@link SecurityFilterChainBridge}.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
public class SecurityFilterChainBridgeTest {

  @Test
  @DisplayName("createCorsConfigurationSource permits browser SPA origins and idempotency headers")
  public void createCorsConfigurationSource_PermitsAllOriginPatternsAndSpaHeaders() {
    final Object rawSource = SecurityFilterChainBridge.createCorsConfigurationSource();
    assertThat(rawSource).isInstanceOf(UrlBasedCorsConfigurationSource.class);

    final UrlBasedCorsConfigurationSource source = (UrlBasedCorsConfigurationSource) rawSource;
    final MockHttpServletRequest request =
        new MockHttpServletRequest(
            io.github.natswarchuan.common.constant.CommonConstant.HTTP_METHOD_POST,
            "/api/v1/auth/token");
    request.addHeader(HttpHeaderConstant.HEADER_ORIGIN, "http://localhost:3000");

    final CorsConfiguration config = source.getCorsConfiguration(request);
    assertThat(config).isNotNull();
    assertThat(config.getAllowedOriginPatterns())
        .containsExactly(SecurityConstant.CORS_ALLOWED_ORIGIN_PATTERN_ALL);
    assertThat(config.checkOrigin("http://localhost:3000")).isEqualTo("http://localhost:3000");
    assertThat(config.getAllowedHeaders())
        .contains(
            HttpHeaderConstant.HEADER_CONTENT_TYPE,
            HttpHeaderConstant.HEADER_AUTHORIZATION,
            HttpHeaderConstant.HEADER_X_IDEMPOTENCY_KEY,
            HttpHeaderConstant.HEADER_IDEMPOTENCY_KEY,
            HttpHeaderConstant.HEADER_CUSTOM_LANGUAGE);
  }
}
