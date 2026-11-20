package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import java.lang.reflect.Proxy;
import java.util.Objects;

/**
 * Pure Java reflection bridge configuring Spring Security 401/403 exception handlers, OWASP HTTP
 * security headers, and path authorization rules on {@code HttpSecurity}.
 *
 * @author NatswarChuan
 * @version 0.0.1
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
   * @param authenticationEntryPoint 401 handler
   * @param accessDeniedHandler 403 handler
   * @throws Exception if configuration fails
   */
  public static void configureExceptionHandlingReflectively(
      final Object http,
      final Class<?> customizerClass,
      final CustomAuthenticationEntryPoint authenticationEntryPoint,
      final CustomAccessDeniedHandler accessDeniedHandler)
      throws Exception {
    final Class<?> entryPointInterface =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_AUTHENTICATION_ENTRY_POINT);
    final Object entryPointProxy = Proxy.newProxyInstance(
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
    final Class<?> deniedHandlerInterface =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_ACCESS_DENIED_HANDLER);
    final Object deniedHandlerProxy = Proxy.newProxyInstance(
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
    final Object exCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        configurer -> {
          SecurityFilterChainBridge.invokeAccessibleMethod(
              configurer,
              CommonConstant.STR_AUTHENTICATION_ENTRY_POINT,
              new Class<?>[] {entryPointInterface},
              entryPointProxy);
          SecurityFilterChainBridge.invokeAccessibleMethod(
              configurer,
              CommonConstant.STR_ACCESS_DENIED_HANDLER,
              new Class<?>[] {deniedHandlerInterface},
              deniedHandlerProxy);
        });
    SecurityFilterChainBridge.invokeAccessibleMethod(
        http, CommonConstant.STR_EXCEPTION_HANDLING, new Class<?>[] {customizerClass}, exCustomizer);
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
        http, CommonConstant.STR_HEADERS, new Class<?>[] {customizerClass}, headersCustomizer);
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
    final Object frameCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        frame -> SecurityFilterChainBridge.invokeAccessibleMethod(
            frame, CommonConstant.STR_DENY, new Class<?>[CommonConstant.ZERO]));
    SecurityFilterChainBridge.invokeAccessibleMethod(
        headers,
        CommonConstant.STR_FRAME_OPTIONS,
        new Class<?>[] {customizerClass},
        frameCustomizer);

    final Object cspCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        csp -> SecurityFilterChainBridge.invokeAccessibleMethod(
            csp,
            CommonConstant.STR_POLICY_DIRECTIVES,
            new Class<?>[] {String.class},
            SecurityConstant.CSP_POLICY));
    SecurityFilterChainBridge.invokeAccessibleMethod(
        headers,
        CommonConstant.STR_CONTENT_SECURITY_POLICY,
        new Class<?>[] {customizerClass},
        cspCustomizer);

    final Object permCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        perm -> SecurityFilterChainBridge.invokeAccessibleMethod(
            perm,
            CommonConstant.STR_POLICY,
            new Class<?>[] {String.class},
            SecurityConstant.PERMISSIONS_POLICY));
    SecurityFilterChainBridge.invokeAccessibleMethod(
        headers,
        CommonConstant.STR_PERMISSIONS_POLICY,
        new Class<?>[] {customizerClass},
        permCustomizer);
  }

  /**
   * Configures Referrer-Policy and Strict-Transport-Security (HSTS) headers.
   *
   * @param headers HeadersConfigurer instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public static void configureReferrerAndHstsHeaders(
      final Object headers, final Class<?> customizerClass) throws Exception {
    final Class<?> refPolicyClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REFERRER_POLICY);
    final Object refPolicyEnum = Enum.valueOf(
        (Class<Enum>) refPolicyClass, CommonConstant.STR_STRICT_ORIGIN_WHEN_CROSS_ORIGIN);
    final Object refCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        ref -> SecurityFilterChainBridge.invokeAccessibleMethod(
            ref, CommonConstant.STR_POLICY, new Class<?>[] {refPolicyClass}, refPolicyEnum));
    SecurityFilterChainBridge.invokeAccessibleMethod(
        headers, CommonConstant.STR_REFERRER_POLICY, new Class<?>[] {customizerClass}, refCustomizer);

    final Object hstsCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        hsts -> {
          SecurityFilterChainBridge.invokeAccessibleMethod(
              hsts, CommonConstant.STR_INCLUDE_SUB_DOMAINS, new Class<?>[] {boolean.class}, true);
          SecurityFilterChainBridge.invokeAccessibleMethod(
              hsts,
              CommonConstant.STR_MAX_AGE_IN_SECONDS,
              new Class<?>[] {long.class},
              SecurityConstant.CORS_MAX_AGE_SECONDS);
        });
    SecurityFilterChainBridge.invokeAccessibleMethod(
        headers,
        CommonConstant.STR_HTTP_STRICT_TRANSPORT_SECURITY,
        new Class<?>[] {customizerClass},
        hstsCustomizer);
  }

  /**
   * Reflectively configures HTTP request authorization rules on HttpSecurity.
   *
   * @param http HttpSecurity instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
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
    final Object authCustomizer = SecurityFilterChainBridge.createCustomizerProxy(
        customizerClass,
        auth -> {
          final Object matcherUrl = SecurityFilterChainBridge.invokeAccessibleMethod(
              auth,
              CommonConstant.STR_REQUEST_MATCHERS,
              new Class<?>[] {String[].class},
              (Object) publicPaths);
          SecurityFilterChainBridge.invokeAccessibleMethod(
              matcherUrl, CommonConstant.STR_PERMIT_ALL, new Class<?>[CommonConstant.ZERO]);

          final Object anyReq = SecurityFilterChainBridge.invokeAccessibleMethod(
              auth, CommonConstant.STR_ANY_REQUEST, new Class<?>[CommonConstant.ZERO]);
          SecurityFilterChainBridge.invokeAccessibleMethod(
              anyReq, CommonConstant.STR_AUTHENTICATED, new Class<?>[CommonConstant.ZERO]);
        });
    SecurityFilterChainBridge.invokeAccessibleMethod(
        http,
        CommonConstant.STR_AUTHORIZE_HTTP_REQUESTS,
        new Class<?>[] {customizerClass},
        authCustomizer);
  }
}

