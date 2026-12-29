package io.github.natswarchuan.core.bridge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.customization.helper.SpringEcosystemCustomizerRegistryHelper;
import io.github.natswarchuan.module.security.dto.SecurityFilterChainBuildDto;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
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
  @DisplayName(
      "createCorsConfigurationSource fails closed by default and permits configured origins and SPA headers")
  public void
      createCorsConfigurationSource_FailsClosedByDefaultAndPermitsConfiguredOriginsAndSpaHeaders() {
    final Object rawDefaultSource = SecurityFilterChainBridge.createCorsConfigurationSource();
    assertThat(rawDefaultSource).isInstanceOf(UrlBasedCorsConfigurationSource.class);

    final UrlBasedCorsConfigurationSource defaultSource =
        (UrlBasedCorsConfigurationSource) rawDefaultSource;
    final MockHttpServletRequest request =
        new MockHttpServletRequest(
            io.github.natswarchuan.common.constant.CommonConstant.HTTP_METHOD_POST,
            "/api/v1/auth/token");
    request.addHeader(HttpHeaderConstant.HEADER_ORIGIN, "http://localhost:3000");

    final CorsConfiguration defaultConfig = defaultSource.getCorsConfiguration(request);
    assertThat(defaultConfig).isNotNull();
    assertThat(defaultConfig.getAllowedOriginPatterns()).isEmpty();
    assertThat(defaultConfig.checkOrigin("http://localhost:3000")).isNull();
    assertThat(defaultConfig.getAllowedHeaders())
        .contains(
            HttpHeaderConstant.HEADER_CONTENT_TYPE,
            HttpHeaderConstant.HEADER_AUTHORIZATION,
            HttpHeaderConstant.HEADER_X_IDEMPOTENCY_KEY,
            HttpHeaderConstant.HEADER_IDEMPOTENCY_KEY,
            HttpHeaderConstant.HEADER_CUSTOM_LANGUAGE);

    final ControllerToApiProperties blankProps = new ControllerToApiProperties();
    final CorsConfiguration blankConfig =
        ((UrlBasedCorsConfigurationSource)
                SecurityFilterChainBridge.createCorsConfigurationSource(blankProps))
            .getCorsConfiguration(request);
    assertThat(blankConfig).isNotNull();
    assertThat(blankConfig.getAllowedOriginPatterns()).isEmpty();
    assertThat(blankConfig.checkOrigin("http://localhost:3000")).isNull();

    final ControllerToApiProperties configuredProps = new ControllerToApiProperties();
    configuredProps
        .getSecurity()
        .setCorsAllowedOriginPatterns("http://localhost:3000, https://app.example.com");
    final CorsConfiguration configuredConfig =
        ((UrlBasedCorsConfigurationSource)
                SecurityFilterChainBridge.createCorsConfigurationSource(configuredProps))
            .getCorsConfiguration(request);
    assertThat(configuredConfig).isNotNull();
    assertThat(configuredConfig.getAllowedOriginPatterns())
        .containsExactly("http://localhost:3000", "https://app.example.com");
    assertThat(configuredConfig.checkOrigin("http://localhost:3000"))
        .isEqualTo("http://localhost:3000");
    assertThat(configuredConfig.checkOrigin("https://evil.example")).isNull();
  }

  @Test
  @DisplayName("SecurityIdentityCustomizer filter-chain hooks execute BEFORE .anyRequest().authenticated()")
  public void buildSecurityFilterChain_RunsCustomizersBeforeAnyRequestCatchAll() throws Exception {
    final OrderVerifyingSecurityCustomizerFixture fixture =
        new OrderVerifyingSecurityCustomizerFixture();
    final ControllerToApiProperties props = new ControllerToApiProperties();
    final SpringEcosystemCustomizerRegistryHelper registry =
        new SpringEcosystemCustomizerRegistryHelper(
            List.of(), List.of(), List.of(fixture), List.of(), List.of(), List.of(), List.of());

    try (GenericApplicationContext appCtx = new GenericApplicationContext()) {
      appCtx.registerBean(ControllerToApiProperties.class, () -> props);
      appCtx.registerBean(SpringEcosystemCustomizerRegistryHelper.class, () -> registry);
      appCtx.refresh();

      final TestPassthroughObjectPostProcessor postProcessor =
          new TestPassthroughObjectPostProcessor();
      final AuthenticationManagerBuilder authBuilder =
          new AuthenticationManagerBuilder(postProcessor);
      final Map<Class<?>, Object> sharedObjects = new HashMap<>();
      sharedObjects.put(ApplicationContext.class, appCtx);
      final HttpSecurity http = new HttpSecurity(postProcessor, authBuilder, sharedObjects);

      final ObjectMapper mapper = new ObjectMapper();
      final JwtAuthenticationFilter jwtFilter =
          new JwtAuthenticationFilter(mock(JwtTokenProviderHelper.class), null, registry);
      final Object chain =
          SecurityFilterChainBridge.buildSecurityFilterChain(
              http,
              SecurityFilterChainBuildDto.builder()
                  .corsConfigurationSource(
                      SecurityFilterChainBridge.createCorsConfigurationSource())
                  .jwtAuthenticationFilter(jwtFilter)
                  .authenticationEntryPoint(new CustomAuthenticationEntryPoint(mapper))
                  .accessDeniedHandler(new CustomAccessDeniedHandler(mapper))
                  .build());

      assertThat(fixture.getCustomizerExecuted().get()).isTrue();
      assertThat(chain).isInstanceOf(SecurityFilterChain.class);
    }
  }
}
