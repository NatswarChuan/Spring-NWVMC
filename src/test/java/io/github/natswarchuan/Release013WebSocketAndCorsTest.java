package io.github.natswarchuan;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.config.resolver.HeaderLocaleResolver;
import io.github.natswarchuan.constant.Release013TestConstant;
import io.github.natswarchuan.core.bridge.OrderVerifyingSecurityCustomizerFixture;
import io.github.natswarchuan.core.bridge.SecurityExposurePolicyBridge;
import io.github.natswarchuan.core.bridge.SecurityFilterChainBridge;
import io.github.natswarchuan.core.bridge.TestPassthroughObjectPostProcessor;
import io.github.natswarchuan.customization.helper.SpringEcosystemCustomizerRegistryHelper;
import io.github.natswarchuan.module.realtime.websocket.config.WebSocketStompConfig;
import io.github.natswarchuan.module.realtime.websocket.util.WebSocketSecurityUtil;
import io.github.natswarchuan.module.security.dto.SecurityFilterChainBuildDto;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * Release 0.1.3 verification suite covering configured CORS origins, 1-year HSTS, WebSocket
 * auto-bridge, and fail-closed WebSocket handshakes.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@DisplayName("Release 0.1.3 CORS, HSTS & WebSocket Auto-Bridge Tests")
public class Release013WebSocketAndCorsTest {

  @Test
  @DisplayName("SecurityFilterChainBridge honors configured CORS origins & 1-year HSTS")
  public void securityCorsAndHeaders_EnforceConfiguredOriginsAndOneYearHsts() throws Exception {
    final ControllerToApiProperties props = new ControllerToApiProperties();
    props.getSecurity().setCorsAllowedOriginPatterns(Release013TestConstant.ORIGIN_CONSOLE);
    final UrlBasedCorsConfigurationSource source =
        (UrlBasedCorsConfigurationSource)
            SecurityFilterChainBridge.createCorsConfigurationSource(props);
    final CorsConfiguration corsConfig =
        source.getCorsConfiguration(
            new MockHttpServletRequest(
                CommonConstant.HTTP_METHOD_GET, Release013TestConstant.PATH_WS_CONNECT));
    assertThat(corsConfig).isNotNull();
    assertThat(corsConfig.getAllowedOriginPatterns())
        .containsExactly(Release013TestConstant.ORIGIN_CONSOLE);
    assertThat(corsConfig.checkOrigin(Release013TestConstant.ORIGIN_UNTRUSTED)).isNull();

    final SecurityFilterChain chain = buildSampleSecurityFilterChain(props, source);
    final MockHttpServletRequest httpsReq =
        new MockHttpServletRequest(
            CommonConstant.HTTP_METHOD_GET, SecurityConstant.PATH_ACTUATOR_HEALTH);
    httpsReq.setSecure(true);
    final MockHttpServletResponse resp = new MockHttpServletResponse();
    new FilterChainProxy(chain).doFilter(httpsReq, resp, new MockFilterChain());
    assertThat(resp.getHeader(SecurityConstant.HEADER_STRICT_TRANSPORT_SECURITY))
        .contains(Release013TestConstant.HSTS_MAX_AGE_DIRECTIVE)
        .contains(Release013TestConstant.HSTS_INCLUDE_SUBDOMAINS);
  }

  @Test
  @DisplayName("WebSocket/STOMP fails closed without config, bridges configurer, and proxies LocaleResolver")
  public void webSocketAndLocale_FailClosedExposeWsConnectAndBridgeConfigurer() {
    assertThat(SecurityExposurePolicyBridge.resolvePublicPaths(false, true))
        .contains(SecurityConstant.PATH_WS_CONNECT_ALL)
        .doesNotContain(SecurityConstant.PATH_WS_ALL);

    final MockHttpServletRequest wsReq =
        new MockHttpServletRequest(
            CommonConstant.HTTP_METHOD_GET, Release013TestConstant.PATH_WS_CONNECT);
    assertThat(WebSocketSecurityUtil.isHandshakeAuthorized(wsReq, null, null)).isFalse();

    final WebSocketStompConfig stompConfig =
        new WebSocketStompConfig(new ControllerToApiProperties(), null);
    assertThat(stompConfig.webSocketMessageBrokerConfigurer())
        .isInstanceOf(WebSocketMessageBrokerConfigurer.class);

    assertThat(
            (LocaleResolver)
                HeaderLocaleResolver.createProxy(
                    new HeaderLocaleResolver(new ControllerToApiProperties())))
        .isInstanceOf(LocaleResolver.class);
  }

  /** Builds a real SecurityFilterChain verifying reflective OWASP HSTS header output. */
  public SecurityFilterChain buildSampleSecurityFilterChain(
      final ControllerToApiProperties props, final UrlBasedCorsConfigurationSource source)
      throws Exception {
    final AuthenticationManagerBuilder authBuilder =
        new AuthenticationManagerBuilder(new TestPassthroughObjectPostProcessor());
    try (GenericApplicationContext ctx = new GenericApplicationContext()) {
      ctx.registerBean(ControllerToApiProperties.class, () -> props);
      ctx.refresh();
      final Map<Class<?>, Object> shared = new HashMap<>();
      shared.put(ApplicationContext.class, ctx);
      final HttpSecurity http =
          new HttpSecurity(new TestPassthroughObjectPostProcessor(), authBuilder, shared);
      final ObjectMapper mapper = new ObjectMapper();
      final SpringEcosystemCustomizerRegistryHelper registry =
          new SpringEcosystemCustomizerRegistryHelper(
              List.of(),
              List.of(),
              List.of(new OrderVerifyingSecurityCustomizerFixture()),
              List.of(),
              List.of(),
              List.of(),
              List.of());
      final JwtAuthenticationFilter jwtFilter = new JwtAuthenticationFilter(null, null, registry);
      return (SecurityFilterChain)
          SecurityFilterChainBridge.buildSecurityFilterChain(
              http,
              SecurityFilterChainBuildDto.builder()
                  .corsConfigurationSource(source)
                  .jwtAuthenticationFilter(jwtFilter)
                  .authenticationEntryPoint(new CustomAuthenticationEntryPoint(mapper))
                  .accessDeniedHandler(new CustomAccessDeniedHandler(mapper))
                  .build());
    }
  }
}
