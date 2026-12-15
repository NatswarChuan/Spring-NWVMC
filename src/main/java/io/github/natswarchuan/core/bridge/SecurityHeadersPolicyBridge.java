package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.dto.ReflectiveInvocationRequestDto;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.security.dto.SecurityExceptionHandlersDto;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import java.lang.reflect.Proxy;
import java.util.Objects;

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

  /**
   * Configures 401 and 403 exception handlers on HttpSecurity.
   *
   * @param http HttpSecurity instance
   * @param customizerClass Customizer interface class
   * @param handlers bundled 401 and 403 exception handlers
   * @throws Exception if configuration fails
   */
  public static void configureExceptionHandlingReflectively(
      final Object http,
      final Class<?> customizerClass,
      final SecurityExceptionHandlersDto handlers)
      throws Exception {
    final Class<?> entryPointInterface =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_AUTHENTICATION_ENTRY_POINT);
    final Class<?> deniedHandlerInterface =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_ACCESS_DENIED_HANDLER);
    final Object entryPointProxy =
        createAuthenticationEntryPointProxy(entryPointInterface, handlers.getAuthenticationEntryPoint());
    final Object deniedHandlerProxy =
        createAccessDeniedHandlerProxy(deniedHandlerInterface, handlers.getAccessDeniedHandler());
    final Object exCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        configurer -> {
          SecurityFilterChainBridge.invokeAccessibleMethod(
              ReflectiveInvocationRequestDto.builder()
                  .target(configurer)
                  .methodName(CommonConstant.STR_AUTHENTICATION_ENTRY_POINT)
                  .paramTypes(new Class<?>[] {entryPointInterface})
                  .args(new Object[] {entryPointProxy})
                  .build());
          SecurityFilterChainBridge.invokeAccessibleMethod(
              ReflectiveInvocationRequestDto.builder()
                  .target(configurer)
                  .methodName(CommonConstant.STR_ACCESS_DENIED_HANDLER)
                  .paramTypes(new Class<?>[] {deniedHandlerInterface})
                  .args(new Object[] {deniedHandlerProxy})
                  .build());
        });
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(http)
            .methodName(CommonConstant.STR_EXCEPTION_HANDLING)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {exCustomizer})
            .build());
  }

  /**
   * Builds a dynamic proxy adapting {@link CustomAuthenticationEntryPoint} to Spring Security.
   *
   * @param entryPointInterface Spring {@code AuthenticationEntryPoint} class
   * @param authenticationEntryPoint framework 401 handler
   * @return dynamic proxy implementing {@code AuthenticationEntryPoint}
   */
  public static Object createAuthenticationEntryPointProxy(
      final Class<?> entryPointInterface,
      final CustomAuthenticationEntryPoint authenticationEntryPoint) {
    return Proxy.newProxyInstance(
        entryPointInterface.getClassLoader(),
        new Class<?>[] {entryPointInterface},
        (proxy, method, args) -> {
          if (Objects.equals(method.getName(), CommonConstant.STR_COMMENCE)) {
            authenticationEntryPoint.commence(
                args[CommonConstant.ZERO],
                args[CommonConstant.ONE],
                (Exception) args[CommonConstant.TWO]);
          }
          return null;
        });
  }

  /**
   * Builds a dynamic proxy adapting {@link CustomAccessDeniedHandler} to Spring Security.
   *
   * @param deniedHandlerInterface Spring {@code AccessDeniedHandler} class
   * @param accessDeniedHandler framework 403 handler
   * @return dynamic proxy implementing {@code AccessDeniedHandler}
   */
  public static Object createAccessDeniedHandlerProxy(
      final Class<?> deniedHandlerInterface,
      final CustomAccessDeniedHandler accessDeniedHandler) {
    return Proxy.newProxyInstance(
        deniedHandlerInterface.getClassLoader(),
        new Class<?>[] {deniedHandlerInterface},
        (proxy, method, args) -> {
          if (Objects.equals(method.getName(), CommonConstant.STR_HANDLE)) {
            accessDeniedHandler.handle(
                args[CommonConstant.ZERO],
                args[CommonConstant.ONE],
                (Exception) args[CommonConstant.TWO]);
          }
          return null;
        });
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
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(headers)
            .methodName(CommonConstant.STR_PERMISSIONS_POLICY)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {permCustomizer})
            .build());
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

  /**
   * Configures public permit-all routes with explicit Developer Studio route exposure policy.
   *
   * @param http HttpSecurity instance
   * @param customizerClass Customizer interface class
   * @param studioEnabled {@code true} to allow unauthenticated GET access to {@code /system/**}
   * @throws Exception if reflective configuration fails
   */
  public static void configureAuthorizedRequestsReflectively(
      final Object http, final Class<?> customizerClass, final boolean studioEnabled)
      throws Exception {
    final boolean requireAuth =
        SecurityExposurePolicyBridge.resolveRequireAuthenticatedApiPaths(http);
    final String[] publicPaths =
        SecurityExposurePolicyBridge.resolvePublicPaths(studioEnabled, requireAuth);
    final Object authCustomizer =
        SecurityFilterChainBridge.createCustomizerProxy(
            customizerClass, auth -> configureAuthorizedMatcherRules(auth, publicPaths));
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(http)
            .methodName(CommonConstant.STR_AUTHORIZE_HTTP_REQUESTS)
            .paramTypes(new Class<?>[] {customizerClass})
            .args(new Object[] {authCustomizer})
            .build());
  }

  /**
   * Binds public {@code requestMatchers(...).permitAll()} rules followed by authenticated
   * catch-all rules on Spring Security's authorization registry.
   *
   * @param auth {@code AuthorizeHttpRequestsConfigurer.AuthorizationManagerRequestMatcherRegistry}
   * @param publicPaths public allowlisted URL patterns
   * @throws Exception if reflective configuration fails
   */
  public static void configureAuthorizedMatcherRules(
      final Object auth, final String[] publicPaths) throws Exception {
    final Object matcherUrl =
        SecurityFilterChainBridge.invokeAccessibleMethod(
            ReflectiveInvocationRequestDto.builder()
                .target(auth)
                .methodName(CommonConstant.STR_REQUEST_MATCHERS)
                .paramTypes(new Class<?>[] {String[].class})
                .args(new Object[] {publicPaths})
                .build());
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(matcherUrl)
            .methodName(CommonConstant.STR_PERMIT_ALL)
            .paramTypes(new Class<?>[CommonConstant.ZERO])
            .build());
    final Object anyReq =
        SecurityFilterChainBridge.invokeAccessibleMethod(
            ReflectiveInvocationRequestDto.builder()
                .target(auth)
                .methodName(CommonConstant.STR_ANY_REQUEST)
                .paramTypes(new Class<?>[CommonConstant.ZERO])
                .build());
    SecurityFilterChainBridge.invokeAccessibleMethod(
        ReflectiveInvocationRequestDto.builder()
            .target(anyReq)
            .methodName(CommonConstant.STR_AUTHENTICATED)
            .paramTypes(new Class<?>[CommonConstant.ZERO])
            .build());
  }
}

