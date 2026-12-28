package io.github.natswarchuan.config;


import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.SecurityRuntimeBridge;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import io.github.natswarchuan.module.security.dto.SecurityFilterChainBuildDto;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise security configuration establishing stateless JWT authentication and OWASP Top 10 headers.
 *
 * <p>Pure Java configuration declaring zero compile-time Spring Security imports, delegating
 * reflective filter chain construction to {@link SecurityRuntimeBridge}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Slf4j
@AutoConfigurationBean
@RequiredArgsConstructor
public class SecurityConfig {

  private final RuntimeContext frameworkContext;

  /**
   * Configures the stateless SecurityFilterChain reflectively.
   *
   * @param jwtAuthenticationFilter the JWT authentication filter
   * @param authenticationEntryPoint the entry point handling unauthorized requests (HTTP 401)
   * @param accessDeniedHandler the handler for forbidden requests (HTTP 403)
   * @return the configured SecurityFilterChain
   */
  @AutoBean(targetTypeName = BridgeConstant.CLASS_SECURITY_FILTER_CHAIN)
  public Object securityFilterChain(
      final JwtAuthenticationFilter jwtAuthenticationFilter,
      final CustomAuthenticationEntryPoint authenticationEntryPoint,
      final CustomAccessDeniedHandler accessDeniedHandler) {
    try {
      final Class<?> httpClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_HTTP_SECURITY);
      Object http = frameworkContext.getBean(httpClass);
      if (Objects.isNull(http)) {
        http = frameworkContext.getBean(BridgeConstant.BEAN_HTTP_SECURITY_PROTOTYPE);
      }
      if (Objects.isNull(http)) {
        log.error(CommonConstant.STR_HTTP_SECURITY_PROTOTYPE_BEAN_NOT_AVA);
        throw new InvalidConfigurationException(
            SecurityConstant.ERR_INVALID_CONFIGURATION,
            CommonConstant.STR_HTTP_SECURITY_PROTOTYPE_BEAN_NOT_AVA);
      }
      final Object corsSource = resolveHostOrDefaultCorsSource();
      return SecurityRuntimeBridge.buildSecurityFilterChain(
          http,
          SecurityFilterChainBuildDto.builder()
              .corsConfigurationSource(corsSource)
              .jwtAuthenticationFilter(jwtAuthenticationFilter)
              .authenticationEntryPoint(authenticationEntryPoint)
              .accessDeniedHandler(accessDeniedHandler)
              .build());
    } catch (final InvalidConfigurationException ex) {
      throw ex;
    } catch (final Exception ex) {
      log.error(CommonConstant.STR_REFLECTIVE_SECURITY_FILTER_CHAIN_RES, ex.getMessage(), ex);
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, ex.getMessage());
    }
  }

  /** Resolves host-supplied {@code CorsConfigurationSource} bean if registered, else default. */
  public Object resolveHostOrDefaultCorsSource() {
    if (Objects.isNull(frameworkContext)) {
      return corsConfigurationSource();
    }
    final Class<?> corsClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_CORS_CONFIGURATION_SOURCE);
    if (Objects.isNull(corsClass)) {
      return corsConfigurationSource();
    }
    final Object hostCors = frameworkContext.getBean(corsClass);
    if (Objects.nonNull(hostCors)) {
      return hostCors;
    }
    return corsConfigurationSource();
  }

  /**
   * Initializes the secure Cross-Origin Resource Sharing (CORS) configuration source reflectively.
   *
   * @return the configured CorsConfigurationSource
   */
  @AutoBean(targetTypeName = BridgeConstant.CLASS_CORS_CONFIGURATION_SOURCE)
  public Object corsConfigurationSource() {
    ControllerToApiProperties props = null;
    if (Objects.nonNull(frameworkContext)) {
      props = frameworkContext.getBean(ControllerToApiProperties.class);
    }
    return SecurityRuntimeBridge.createCorsConfigurationSource(props);
  }
}
