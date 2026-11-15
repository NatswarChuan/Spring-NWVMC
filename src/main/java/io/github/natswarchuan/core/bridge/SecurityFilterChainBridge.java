package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.natswarchuan.filter.TraceIdFilter;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

/**
 * Pure Java reflection bridge dedicated to building the host stateless SecurityFilterChain and
 * CORS configuration source via cached metadata lookups.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public final class SecurityFilterChainBridge {

  private SecurityFilterChainBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Reflectively initializes the secure Cross-Origin Resource Sharing (CORS) configuration
   * source.
   *
   * @return configured CorsConfigurationSource instance
   */
  public static Object createCorsConfigurationSource() {
    try {
      final Class<?> corsConfigClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_CORS_CONFIGURATION);
      final Object config =
          ReflectionMetadataCacheUtil.resolveConstructor(corsConfigClass).newInstance();
      ReflectionMetadataCacheUtil
          .resolveMethod(
              corsConfigClass, CommonConstant.STR_SET_ALLOWED_ORIGIN_PATTERNS, List.class)
          .invoke(config, List.of(CommonConstant.SQL_LIKE_WILDCARD));
      ReflectionMetadataCacheUtil
          .resolveMethod(corsConfigClass, CommonConstant.STR_SET_ALLOWED_METHODS, List.class)
          .invoke(
              config,
              List.of(
                  CommonConstant.HTTP_METHOD_GET,
                  CommonConstant.HTTP_METHOD_POST,
                  CommonConstant.HTTP_METHOD_PUT,
                  CommonConstant.HTTP_METHOD_PATCH,
                  CommonConstant.HTTP_METHOD_DELETE,
                  CommonConstant.HTTP_METHOD_OPTIONS));
      ReflectionMetadataCacheUtil
          .resolveMethod(corsConfigClass, CommonConstant.STR_SET_ALLOWED_HEADERS, List.class)
          .invoke(
              config,
              List.of(
                  HttpHeaderConstant.HEADER_TRACE_ID,
                  HttpHeaderConstant.HEADER_FORWARDED_FOR,
                  HttpHeaderConstant.HEADER_USER_AGENT,
                  SecurityConstant.HEADER_RETRY_AFTER,
                  HttpHeaderConstant.HEADER_CONTENT_TYPE,
                  HttpHeaderConstant.HEADER_AUTHORIZATION));
      ReflectionMetadataCacheUtil
          .resolveMethod(corsConfigClass, CommonConstant.STR_SET_EXPOSED_HEADERS, List.class)
          .invoke(
              config,
              List.of(HttpHeaderConstant.HEADER_TRACE_ID, SecurityConstant.HEADER_RETRY_AFTER));
      ReflectionMetadataCacheUtil
          .resolveMethod(corsConfigClass, CommonConstant.STR_SET_MAX_AGE, Long.class)
          .invoke(config, SecurityConstant.CORS_MAX_AGE_SECONDS);

      final Class<?> sourceClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_URL_BASED_CORS_SOURCE);
      final Object source =
          ReflectionMetadataCacheUtil.resolveConstructor(sourceClass).newInstance();
      ReflectionMetadataCacheUtil
          .resolveMethod(
              sourceClass,
              CommonConstant.STR_REGISTER_CORS_CONFIGURATION,
              String.class,
              corsConfigClass)
          .invoke(source, SecurityConstant.PATH_API_V1_ALL, config);
      return source;
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_REFLECTIVE_CREATE_CORS_CONFIGURATION, ex.getMessage());
      return new Object();
    }
  }

  /**
   * Reflectively builds the stateless SecurityFilterChain with JWT authentication and OWASP
   * headers.
   *
   * @param http HttpSecurity builder instance
   * @param corsConfigurationSource CORS configuration source instance
   * @param jwtAuthenticationFilter JWT authentication filter
   * @param authenticationEntryPoint 401 unauthorized entry point
   * @param accessDeniedHandler 403 access denied handler
   * @return built SecurityFilterChain instance
   */
  public static Object buildSecurityFilterChain(
      final Object http,
      final Object corsConfigurationSource,
      final JwtAuthenticationFilter jwtAuthenticationFilter,
      final CustomAuthenticationEntryPoint authenticationEntryPoint,
      final CustomAccessDeniedHandler accessDeniedHandler) {
    try {
      final Class<?> customizerClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SECURITY_CUSTOMIZER);
      configureCsrfCorsAndSession(http, customizerClass, corsConfigurationSource);
      SecurityHeadersPolicyBridge.configureExceptionHandlingReflectively(
          http, customizerClass, authenticationEntryPoint, accessDeniedHandler);
      registerTraceAndJwtFilter(http, jwtAuthenticationFilter);
      SecurityHeadersPolicyBridge.configureSecurityHeadersReflectively(http, customizerClass);
      SecurityHeadersPolicyBridge.configureAuthorizedRequestsReflectively(http, customizerClass);
      return invokeAccessibleMethod(
          http, CommonConstant.STR_BUILD, new Class<?>[CommonConstant.ZERO]);
    } catch (final Exception ex) {
      log.error(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
      throw new ProxyInvocationException(
          CommonConstant.METHOD_SECURITY_FILTER_CHAIN, ex.getMessage());
    }
  }

  /**
   * Disables CSRF, wires CORS configuration, and sets STATELESS session creation policy.
   *
   * @param http HttpSecurity instance
   * @param customizerClass Customizer interface class
   * @param corsConfigurationSource CORS configuration source instance
   * @throws Exception if reflective configuration fails
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public static void configureCsrfCorsAndSession(
      final Object http, final Class<?> customizerClass, final Object corsConfigurationSource)
      throws Exception {
    final Object csrfCustomizer = createCustomizerProxy(
        customizerClass,
        configurer -> invokeAccessibleMethod(
            configurer, CommonConstant.STR_DISABLE, new Class<?>[CommonConstant.ZERO]));
    invokeAccessibleMethod(
        http, CommonConstant.STR_CSRF, new Class<?>[] {customizerClass}, csrfCustomizer);

    final Class<?> corsSourceInterface =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_CORS_CONFIGURATION_SOURCE);
    final Object corsCustomizer = createCustomizerProxy(
        customizerClass,
        configurer -> invokeAccessibleMethod(
            configurer,
            CommonConstant.STR_CONFIGURATION_SOURCE,
            new Class<?>[] {corsSourceInterface},
            corsConfigurationSource));
    invokeAccessibleMethod(
        http, CommonConstant.STR_CORS, new Class<?>[] {customizerClass}, corsCustomizer);

    final Class<?> policyEnumClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SESSION_CREATION_POLICY);
    final Object statelessPolicy =
        Enum.valueOf((Class<Enum>) policyEnumClass, CommonConstant.STR_STATELESS);
    final Object sessionCustomizer = createCustomizerProxy(
        customizerClass,
        configurer -> invokeAccessibleMethod(
            configurer,
            CommonConstant.STR_SESSION_CREATION_POLICY,
            new Class<?>[] {policyEnumClass},
            statelessPolicy));
    invokeAccessibleMethod(
        http,
        CommonConstant.STR_SESSION_MANAGEMENT,
        new Class<?>[] {customizerClass},
        sessionCustomizer);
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
    final TraceIdFilter traceIdFilter = new TraceIdFilter();
    final Filter servletJwtFilter =
        (ServletRequest req, ServletResponse res, FilterChain chain) ->
            executeTraceAndJwtFilter(traceIdFilter, jwtAuthenticationFilter, req, res, chain);
    final Class<?> usernameFilterClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_USERNAME_PASSWORD_AUTH_FILTER);
    invokeAccessibleMethod(
        http,
        CommonConstant.STR_ADD_FILTER_BEFORE,
        new Class<?>[] {Filter.class, Class.class},
        servletJwtFilter,
        usernameFilterClass);
  }

  /**
   * Wraps TraceIdFilter initialization around JWT authentication filter execution if MDC is empty.
   *
   * @param traceIdFilter TraceIdFilter instance
   * @param jwtFilter JwtAuthenticationFilter instance
   * @param req ServletRequest
   * @param res ServletResponse
   * @param chain FilterChain
   * @throws ServletException on checked non-runtime failure
   */
  public static void executeTraceAndJwtFilter(
      final TraceIdFilter traceIdFilter,
      final JwtAuthenticationFilter jwtFilter,
      final ServletRequest req,
      final ServletResponse res,
      final FilterChain chain)
      throws ServletException {
    try {
      if (Objects.isNull(MDC.get(CommonConstant.KEY_TRACE_ID))) {
        traceIdFilter.doFilterInternal(
            DynamicServletFilterBridge.wrapRequest(req),
            DynamicServletFilterBridge.wrapResponse(res),
            (DynamicFilterChain) (dReq, dRes) -> jwtFilter.doFilterInternal(req, res, chain));
        return;
      }
      jwtFilter.doFilterInternal(req, res, chain);
    } catch (final RuntimeException runtimeEx) {
      throw runtimeEx;
    } catch (final Exception ex) {
      throw new ServletException(ex);
    }
  }

  /**
   * Invokes a reflective method via cached lookup with accessibility enabled for package-private
   * DSL builders.
   *
   * @param target target instance
   * @param methodName method name
   * @param paramTypes parameter types
   * @param args arguments
   * @return invocation result
   * @throws Exception if invocation fails
   */
  public static Object invokeAccessibleMethod(
      final Object target,
      final String methodName,
      final Class<?>[] paramTypes,
      final Object... args)
      throws Exception {
    return SecurityCustomizerProxyBridge.invokeAccessibleMethod(
        target, methodName, paramTypes, args);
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
