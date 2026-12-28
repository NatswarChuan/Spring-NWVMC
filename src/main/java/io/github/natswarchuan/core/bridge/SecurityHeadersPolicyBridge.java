package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.dto.ReflectiveInvocationRequestDto;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.security.dto.SecurityExceptionHandlersDto;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;

/**
 * Pure Java reflection bridge configuring Spring Security 401/403 exception handlers, OWASP HTTP
 * security headers, and path authorization rules on {@code HttpSecurity}.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-11-15
 */
public final class SecurityHeadersPolicyBridge {

  private SecurityHeadersPolicyBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Configures 401 and 403 exception handlers on HttpSecurity. */
  public static void configureExceptionHandlingReflectively(
      final Object http,
      final Class<?> customizerClass,
      final SecurityExceptionHandlersDto handlers)
      throws Exception {
    SecurityExceptionHandlerProxyBridge.configureExceptionHandlingReflectively(
        http, customizerClass, handlers);
  }

  /** Builds a dynamic proxy adapting {@link CustomAuthenticationEntryPoint}. */
  public static Object createAuthenticationEntryPointProxy(
      final Class<?> entryPointInterface,
      final CustomAuthenticationEntryPoint authenticationEntryPoint) {
    return SecurityExceptionHandlerProxyBridge.createAuthenticationEntryPointProxy(
        entryPointInterface, authenticationEntryPoint);
  }

  /** Builds a dynamic proxy adapting {@link CustomAccessDeniedHandler}. */
  public static Object createAccessDeniedHandlerProxy(
      final Class<?> deniedHandlerInterface,
      final CustomAccessDeniedHandler accessDeniedHandler) {
    return SecurityExceptionHandlerProxyBridge.createAccessDeniedHandlerProxy(
        deniedHandlerInterface, accessDeniedHandler);
  }

  /**
   * Reflectively configures OWASP Top 10 HTTP security headers on HttpSecurity.
   *
   * @param http HttpSecurity instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
  public static void configureSecurityHeadersReflectively(
      final Object http, final Class<?> customizerClass) throws Exception {
    final Object headersCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        headers -> {
          configureFrameAndPolicyHeaders(headers, customizerClass);
          configureReferrerAndHstsHeaders(headers, customizerClass);
        });
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(http)
            .methodName(CommonConstant.STR_HEADERS)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {headersCustomizer})
            .build());
  }

  /**
   * Configures X-Frame-Options, Content-Security-Policy, and Permissions-Policy headers.
   *
   * @param headers HeadersConfigurer instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
  public static void configureFrameAndPolicyHeaders(
      final Object headers, final Class<?> customizerClass) throws Exception {
    configureFrameOptionsHeader(headers, customizerClass);
    configureCspAndPermissionsHeaders(headers, customizerClass);
  }

  /**
   * Configures X-Frame-Options {@code DENY} directive on HeadersConfigurer.
   *
   * @param headers HeadersConfigurer instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
  public static void configureFrameOptionsHeader(
      final Object headers, final Class<?> customizerClass) throws Exception {
    final Object frameCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        frame -> SecurityFilterChainBridge.invokeAccessibleMethod(
            ReflectiveInvocationRequestDto.builder()
                .target(frame)
                .methodName(CommonConstant.STR_DENY)
                .paramTypes(new Class<?>[CommonConstant.ZERO])
                .build()));
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(headers)
            .methodName(CommonConstant.STR_FRAME_OPTIONS)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {frameCustomizer})
            .build());
  }

  /**
   * Configures Content-Security-Policy and Permissions-Policy directives on HeadersConfigurer.
   *
   * @param headers HeadersConfigurer instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
  public static void configureCspAndPermissionsHeaders(
      final Object headers, final Class<?> customizerClass) throws Exception {
    final Object cspCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        csp -> SecurityFilterChainBridge.invokeAccessibleMethod(
            ReflectiveInvocationRequestDto.builder()
                .target(csp)
                .methodName(CommonConstant.STR_POLICY_DIRECTIVES)
                .paramTypes(new Class<?>[] {String.class})
                .args(new Object[] {SecurityConstant.CSP_POLICY})
                .build()));
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(headers)
            .methodName(CommonConstant.STR_CONTENT_SECURITY_POLICY)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {cspCustomizer})
            .build());

    final Object permCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        perm -> SecurityFilterChainBridge.invokeAccessibleMethod(
            ReflectiveInvocationRequestDto.builder()
                .target(perm)
                .methodName(CommonConstant.STR_POLICY)
                .paramTypes(new Class<?>[] {String.class})
                .args(new Object[] {SecurityConstant.PERMISSIONS_POLICY})
                .build()));
    final String permMethodName = resolvePermissionsPolicyMethodName(headers, customizerClass);
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(headers)
            .methodName(permMethodName)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {permCustomizer})
            .build());
  }

  /** Prefers Boot 3.4+/3.5+ {@code permissionsPolicyHeader} before legacy {@code permissionsPolicy}. */
  public static String resolvePermissionsPolicyMethodName(
      final Object headers, final Class<?> customizerClass) {
    if (java.util.Objects.nonNull(
        ReflectionMetadataCacheUtil.resolveMethod(
            headers.getClass(),
            io.github.natswarchuan.common.constant.BatchCopyConstant.METHOD_PERMISSIONS_POLICY_HEADER,
            customizerClass))) {
      return io.github.natswarchuan.common.constant.BatchCopyConstant.METHOD_PERMISSIONS_POLICY_HEADER;
    }
    return CommonConstant.STR_PERMISSIONS_POLICY;
  }

  /**
   * Configures Referrer-Policy and Strict-Transport-Security (HSTS) headers.
   *
   * @param headers HeadersConfigurer instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
  public static void configureReferrerAndHstsHeaders(
      final Object headers, final Class<?> customizerClass) throws Exception {
    configureReferrerPolicyHeader(headers, customizerClass);
    configureHstsHeaders(headers, customizerClass);
  }

  /**
   * Configures {@code Referrer-Policy: strict-origin-when-cross-origin} on HeadersConfigurer.
   *
   * @param headers HeadersConfigurer instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
  @SuppressWarnings({CommonConstant.SUPPRESS_UNCHECKED, CommonConstant.SUPPRESS_RAWTYPES})
  public static void configureReferrerPolicyHeader(
      final Object headers, final Class<?> customizerClass) throws Exception {
    final Class<?> refPolicyClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REFERRER_POLICY);
    final Object refPolicyEnum = Enum.valueOf(
        (Class<Enum>) refPolicyClass, CommonConstant.STR_STRICT_ORIGIN_WHEN_CROSS_ORIGIN);
    final Object refCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        ref -> SecurityFilterChainBridge.invokeAccessibleMethod(
            ReflectiveInvocationRequestDto.builder()
                .target(ref)
                .methodName(CommonConstant.STR_POLICY)
                .paramTypes(new Class<?>[] {refPolicyClass})
                .args(new Object[] {refPolicyEnum})
                .build()));
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(headers)
            .methodName(CommonConstant.STR_REFERRER_POLICY)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {refCustomizer})
            .build());
  }

  /**
   * Configures HSTS {@code max-age=31536000; includeSubDomains} on HeadersConfigurer.
   *
   * @param headers HeadersConfigurer instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
  public static void configureHstsHeaders(
      final Object headers, final Class<?> customizerClass) throws Exception {
    final Object hstsCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        hsts -> {
          SecurityFilterChainBridge.invokeAccessibleMethod(
              ReflectiveInvocationRequestDto.builder()
                  .target(hsts)
                  .methodName(CommonConstant.STR_INCLUDE_SUB_DOMAINS)
                  .paramTypes(new Class<?>[] {boolean.class})
                  .args(new Object[] {true})
                  .build());
          SecurityFilterChainBridge.invokeAccessibleMethod(
              ReflectiveInvocationRequestDto.builder()
                  .target(hsts)
                  .methodName(CommonConstant.STR_MAX_AGE_IN_SECONDS)
                  .paramTypes(new Class<?>[] {long.class})
                  .args(new Object[] {SecurityConstant.DEFAULT_HSTS_MAX_AGE_SECONDS})
                  .build());
        });
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(headers)
            .methodName(CommonConstant.STR_HTTP_STRICT_TRANSPORT_SECURITY)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {hstsCustomizer})
            .build());
  }

  /**
   * Configures public permit-all routes and requires JWT authentication on all remaining endpoints.
   *
   * @param http HttpSecurity instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
  public static void configureAuthorizedRequestsReflectively(
      final Object http, final Class<?> customizerClass) throws Exception {
    configureAuthorizedRequestsReflectively(
        http, customizerClass, SecurityExposurePolicyBridge.resolveStudioEnabled(http));
  }

  /** Configures public permit-all routes and requires authentication on remaining endpoints. */
  public static void configureAuthorizedRequestsReflectively(
      final Object http, final Class<?> customizerClass, final boolean studioEnabled)
      throws Exception {
    SecurityAuthorizationPolicyBridge.configureAuthorizedRequestsReflectively(
        http, customizerClass, studioEnabled);
  }

  /** Binds public {@code requestMatchers(...).permitAll()} rules followed by authenticated. */
  public static void configureAuthorizedMatcherRules(
      final Object auth, final String[] publicPaths) throws Exception {
    SecurityAuthorizationPolicyBridge.configureAuthorizedMatcherRules(auth, publicPaths);
  }
}

