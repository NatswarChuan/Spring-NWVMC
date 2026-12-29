package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.dto.ReflectiveInvocationRequestDto;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.customization.helper.SpringEcosystemCustomizerRegistryHelper;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.filter.TraceIdFilter;
import io.github.natswarchuan.module.security.dto.SecurityExceptionHandlersDto;
import io.github.natswarchuan.module.security.dto.SecurityFilterChainBuildDto;
import io.github.natswarchuan.module.security.dto.TraceJwtFilterExecutionDto;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge dedicated to building the host stateless SecurityFilterChain and
 * delegating CORS configuration source construction via cached metadata lookups.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-11-08
 */
@Slf4j
public final class SecurityFilterChainBridge {

  private SecurityFilterChainBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Reflectively initializes the secure Cross-Origin Resource Sharing (CORS) configuration source,
   * failing closed with an empty allowed-origin list when unconfigured.
   *
   * @return configured CorsConfigurationSource instance
   */
  public static Object createCorsConfigurationSource() {
    return createCorsConfigurationSource(null);
  }

  /**
   * Reflectively initializes the secure CORS configuration source from {@link
   * ControllerToApiProperties}.
   *
   * @param properties bound framework properties (nullable; fails closed with empty origin list)
   * @return configured CorsConfigurationSource instance
   */
  public static Object createCorsConfigurationSource(final ControllerToApiProperties properties) {
    return SecurityCorsConfigBridge.createCorsConfigurationSource(properties);
  }

  /**
   * Resolves CORS allowed origin patterns, failing closed with an empty list when unset or blank.
   *
   * @param properties framework configuration properties (nullable)
   * @return immutable list of configured origin patterns, or empty list when unset/blank
   */
  public static List<String> resolveCorsOriginPatterns(final ControllerToApiProperties properties) {
    return SecurityCorsConfigBridge.resolveCorsOriginPatterns(properties);
  }

  /**
   * Reflectively builds the stateless SecurityFilterChain with JWT authentication and OWASP
   * headers, invoking registered {@code SecurityIdentityCustomizer} filter-chain hooks prior to
   * build.
   *
   * @param http HttpSecurity builder instance
   * @param request bundled CORS, JWT filter, and 401/403 security handlers
   * @return built SecurityFilterChain instance
   */
  public static Object buildSecurityFilterChain(
      final Object http, final SecurityFilterChainBuildDto request) {
    try {
      final Class<?> customizerClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SECURITY_CUSTOMIZER);
      configureCsrfCorsAndSession(http, customizerClass, request.getCorsConfigurationSource());
      SecurityHeadersPolicyBridge.configureExceptionHandlingReflectively(
          http,
          customizerClass,
          SecurityExceptionHandlersDto.builder()
              .authenticationEntryPoint(request.getAuthenticationEntryPoint())
              .accessDeniedHandler(request.getAccessDeniedHandler())
              .build());
      registerTraceAndJwtFilter(http, request.getJwtAuthenticationFilter());
      SecurityHeadersPolicyBridge.configureSecurityHeadersReflectively(http, customizerClass);
      applyRegisteredSecurityCustomizers(http);
      SecurityHeadersPolicyBridge.configureAuthorizedRequestsReflectively(http, customizerClass);
      return invokeAccessibleMethod(
          ReflectiveInvocationRequestDto.builder()
              .target(http)
              .methodName(CommonConstant.STR_BUILD)
              .paramTypes(new Class<?>[CommonConstant.ZERO])
              .build());
    } catch (final Exception ex) {
      log.error(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
      throw new ProxyInvocationException(
          CommonConstant.METHOD_SECURITY_FILTER_CHAIN, ex.getMessage());
    }
  }

  /**
   * Resolves {@link SpringEcosystemCustomizerRegistryHelper} from HttpSecurity shared context and
   * executes all registered {@code customizeSecurityFilterChain(http)} extensions.
   *
   * @param http Spring Security {@code HttpSecurity} builder instance
   * @throws Exception if a customizer hook fails
   */
  public static void applyRegisteredSecurityCustomizers(final Object http) throws Exception {
    final Object appCtx = SecurityExposurePolicyBridge.resolveApplicationContext(http);
    if (Objects.isNull(appCtx)) {
      return;
    }
    final SpringEcosystemCustomizerRegistryHelper registry =
        SpringRuntimeBridge.getBean(appCtx, SpringEcosystemCustomizerRegistryHelper.class);
    if (Objects.isNull(registry)) {
      return;
    }
    registry.applySecurityFilterCustomizers(http);
  }

  /**
   * Disables CSRF, wires CORS configuration, and sets STATELESS session creation policy.
   *
   * @param http HttpSecurity instance
   * @param customizerClass Customizer interface class
   * @param corsConfigurationSource CORS configuration source instance
   * @throws Exception if reflective configuration fails
   */
  public static void configureCsrfCorsAndSession(
      final Object http, final Class<?> customizerClass, final Object corsConfigurationSource)
      throws Exception {
    configureCsrfDisable(http, customizerClass);
    configureCorsSourcePolicy(http, customizerClass, corsConfigurationSource);
    configureStatelessSessionPolicy(http, customizerClass);
  }

  /**
   * Disables CSRF protection reflectively for stateless bearer JWT APIs.
   *
   * @param http HttpSecurity instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
  public static void configureCsrfDisable(final Object http, final Class<?> customizerClass)
      throws Exception {
    final Object csrfCustomizer = createCustomizerProxy(
        customizerClass,
        configurer -> invokeAccessibleMethod(
            ReflectiveInvocationRequestDto.builder()
                .target(configurer)
                .methodName(CommonConstant.STR_DISABLE)
                .paramTypes(new Class<?>[CommonConstant.ZERO])
                .build()));
    invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(http)
            .methodName(CommonConstant.STR_CSRF)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {csrfCustomizer})
            .build());
  }

  /**
   * Wires configured {@code CorsConfigurationSource} onto HttpSecurity.
   *
   * @param http HttpSecurity instance
   * @param customizerClass Customizer interface class
   * @param corsConfigurationSource CORS configuration source instance
   * @throws Exception if reflective configuration fails
   */
  public static void configureCorsSourcePolicy(
      final Object http, final Class<?> customizerClass, final Object corsConfigurationSource)
      throws Exception {
    final Class<?> corsSourceInterface =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_CORS_CONFIGURATION_SOURCE);
    final Object corsCustomizer = createCustomizerProxy(
        customizerClass,
        configurer -> invokeAccessibleMethod(
            ReflectiveInvocationRequestDto.builder()
                .target(configurer)
                .methodName(CommonConstant.STR_CONFIGURATION_SOURCE)
                .paramTypes(new Class<?>[] {corsSourceInterface})
                .args(new Object[] {corsConfigurationSource})
                .build()));
    invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(http)
            .methodName(CommonConstant.STR_CORS)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {corsCustomizer})
            .build());
  }

  /**
   * Configures stateless session management policy on HttpSecurity.
   *
   * @param http HttpSecurity instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
  @SuppressWarnings({CommonConstant.SUPPRESS_UNCHECKED, CommonConstant.SUPPRESS_RAWTYPES})
  public static void configureStatelessSessionPolicy(
      final Object http, final Class<?> customizerClass) throws Exception {
    final Class<?> policyEnumClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SESSION_CREATION_POLICY);
    final Object statelessPolicy =
        Enum.valueOf((Class<Enum>) policyEnumClass, CommonConstant.STR_STATELESS);
    final Object sessionCustomizer = createCustomizerProxy(
        customizerClass,
        configurer -> invokeAccessibleMethod(
            ReflectiveInvocationRequestDto.builder()
                .target(configurer)
                .methodName(CommonConstant.STR_SESSION_CREATION_POLICY)
                .paramTypes(new Class<?>[] {policyEnumClass})
                .args(new Object[] {statelessPolicy})
                .build()));
    invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(http)
            .methodName(CommonConstant.STR_SESSION_MANAGEMENT)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {sessionCustomizer})
            .build());
  }

  /**
   * Registers the composed TraceId + JWT Servlet Filter before UsernamePasswordAuthenticationFilter.
   *
   * @param http HttpSecurity instance
   * @param jwtAuthenticationFilter JWT authentication filter
   * @throws Exception if filter registration fails
   */
  public static void registerTraceAndJwtFilter(
      final Object http, final JwtAuthenticationFilter jwtAuthenticationFilter) throws Exception {
    final Object appCtx = SecurityExposurePolicyBridge.resolveApplicationContext(http);
    TraceIdFilter traceIdFilter = null;
    if (Objects.nonNull(appCtx)) {
      traceIdFilter = SpringRuntimeBridge.getBean(appCtx, TraceIdFilter.class);
    }
    if (Objects.isNull(traceIdFilter)) {
      traceIdFilter = new TraceIdFilter();
    }
    final TraceIdFilter activeTraceFilter = traceIdFilter;
    final Filter servletJwtFilter =
        (ServletRequest req, ServletResponse res, FilterChain chain) ->
            SecurityCustomizerProxyBridge.executeTraceAndJwtFilter(
                TraceJwtFilterExecutionDto.builder()
                    .traceIdFilter(activeTraceFilter)
                    .jwtFilter(jwtAuthenticationFilter)
                    .request(req)
                    .response(res)
                    .chain(chain)
                    .build());
    final Class<?> usernameFilterClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_USERNAME_PASSWORD_AUTH_FILTER);
    invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(http)
            .methodName(CommonConstant.STR_ADD_FILTER_BEFORE)
            .paramTypes(new Class<?>[] {Filter.class, Class.class})
            .args(new Object[] {servletJwtFilter, usernameFilterClass})
            .build());
  }

  /**
   * Invokes a reflective method via cached lookup with accessibility enabled for package-private
   * DSL builders.
   *
   * @param request bundled target, method name, parameter types, and runtime arguments
   * @return invocation result
   * @throws Exception if invocation fails
   */
  public static Object invokeAccessibleMethod(final ReflectiveInvocationRequestDto request)
      throws Exception {
    return SecurityCustomizerProxyBridge.invokeAccessibleMethod(request);
  }

  /**
   * Creates a dynamic proxy implementing Spring Security Customizer interface.
   *
   * @param customizerClass Customizer interface class
   * @param callback reflective consumer callback
   * @return Customizer proxy instance
   */
  public static Object createCustomizerProxy(
      final Class<?> customizerClass, final ReflectiveCustomizerCallback callback) {
    return SecurityCustomizerProxyBridge.createCustomizerProxy(customizerClass, callback);
  }
}
