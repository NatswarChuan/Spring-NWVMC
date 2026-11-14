package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.HttpHeaderConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.exception.custom.ProxyInvocationException;
import io.github.natswarchuan.filter.TraceIdFilter;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;

/**
 * Pure Java reflection bridge dedicated to building the host stateless SecurityFilterChain, CORS
 * policy, and OWASP security headers.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public final class SecurityFilterChainBridgeHelper {

  private SecurityFilterChainBridgeHelper() {
    // Utility bridge class - prevent instantiation
  }

  /**
   * Reflectively initializes the secure Cross-Origin Resource Sharing (CORS) configuration source.
   *
   * @return configured CorsConfigurationSource instance
   */
  public static Object createCorsConfigurationSource() {
    try {
      final Class<?> corsConfigClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_CORS_CONFIGURATION);
      final Object config = corsConfigClass.getDeclaredConstructor().newInstance();
      ReflectionMetadataCacheUtil.resolveMethod(
              corsConfigClass, "setAllowedOriginPatterns", List.class)
          .invoke(config, List.of(CommonConstant.SQL_LIKE_WILDCARD));
      ReflectionMetadataCacheUtil.resolveMethod(corsConfigClass, "setAllowedMethods", List.class)
          .invoke(
              config,
              List.of(
                  CommonConstant.HTTP_METHOD_GET,
                  CommonConstant.HTTP_METHOD_POST,
                  CommonConstant.HTTP_METHOD_PUT,
                  CommonConstant.HTTP_METHOD_PATCH,
                  CommonConstant.HTTP_METHOD_DELETE,
                  CommonConstant.HTTP_METHOD_OPTIONS));
      ReflectionMetadataCacheUtil.resolveMethod(corsConfigClass, "setAllowedHeaders", List.class)
          .invoke(
              config,
              List.of(
                  HttpHeaderConstant.HEADER_TRACE_ID,
                  HttpHeaderConstant.HEADER_FORWARDED_FOR,
                  HttpHeaderConstant.HEADER_USER_AGENT,
                  SecurityConstant.HEADER_RETRY_AFTER,
                  HttpHeaderConstant.HEADER_CONTENT_TYPE,
                  HttpHeaderConstant.HEADER_AUTHORIZATION));
      ReflectionMetadataCacheUtil.resolveMethod(corsConfigClass, "setExposedHeaders", List.class)
          .invoke(
              config,
              List.of(HttpHeaderConstant.HEADER_TRACE_ID, SecurityConstant.HEADER_RETRY_AFTER));
      ReflectionMetadataCacheUtil.resolveMethod(corsConfigClass, "setMaxAge", Long.class)
          .invoke(config, SecurityConstant.CORS_MAX_AGE_SECONDS);

      final Class<?> sourceClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_URL_BASED_CORS_SOURCE);
      final Object source = sourceClass.getDeclaredConstructor().newInstance();
      ReflectionMetadataCacheUtil.resolveMethod(
              sourceClass, "registerCorsConfiguration", String.class, corsConfigClass)
          .invoke(source, SecurityConstant.PATH_API_V1_ALL, config);
      return source;
    } catch (final Exception ex) {
      log.warn("Reflective createCorsConfigurationSource failed: {}", ex.getMessage());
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

      // 1. Disable CSRF
      final Object csrfCustomizer =
          createCustomizerProxy(
              customizerClass,
              configurer -> {
                invokeAccessibleMethod(configurer, "disable", new Class<?>[0]);
              });
      invokeAccessibleMethod(http, "csrf", new Class<?>[] {customizerClass}, csrfCustomizer);

      // 2. Configure CORS
      final Class<?> corsSourceInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_CORS_CONFIGURATION_SOURCE);
      final Object corsCustomizer =
          createCustomizerProxy(
              customizerClass,
              configurer -> {
                invokeAccessibleMethod(
                    configurer,
                    "configurationSource",
                    new Class<?>[] {corsSourceInterface},
                    corsConfigurationSource);
              });
      invokeAccessibleMethod(http, "cors", new Class<?>[] {customizerClass}, corsCustomizer);

      // 3. Stateless Session Management
      final Class<?> policyEnumClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SESSION_CREATION_POLICY);
      @SuppressWarnings({"unchecked", "rawtypes"})
      final Object statelessPolicy = Enum.valueOf((Class<Enum>) policyEnumClass, "STATELESS");
      final Object sessionCustomizer =
          createCustomizerProxy(
              customizerClass,
              configurer -> {
                invokeAccessibleMethod(
                    configurer,
                    "sessionCreationPolicy",
                    new Class<?>[] {policyEnumClass},
                    statelessPolicy);
              });
      invokeAccessibleMethod(
          http, "sessionManagement", new Class<?>[] {customizerClass}, sessionCustomizer);

      // 4. Exception Handling (401 & 403)
      configureExceptionHandlingReflectively(
          http, customizerClass, authenticationEntryPoint, accessDeniedHandler);

      // 5. Add TraceIdFilter + JWT Filter before UsernamePasswordAuthenticationFilter
      final TraceIdFilter traceIdFilter = new TraceIdFilter();
      final Filter servletJwtFilter =
          (ServletRequest req, ServletResponse res, FilterChain chain) -> {
            try {
              if (Objects.isNull(MDC.get(CommonConstant.KEY_TRACE_ID))) {
                traceIdFilter.doFilterInternal(
                    DynamicServletFilterBridge.wrapRequest(req),
                    DynamicServletFilterBridge.wrapResponse(res),
                    (DynamicFilterChain)
                        (dReq, dRes) -> jwtAuthenticationFilter.doFilterInternal(req, res, chain));
              } else {
                jwtAuthenticationFilter.doFilterInternal(req, res, chain);
              }
            } catch (final RuntimeException runtimeEx) {
              throw runtimeEx;
            } catch (final Exception ex2) {
              throw new ServletException(ex2);
            }
          };
      final Class<?> usernameFilterClass =
          ReflectionMetadataCacheUtil.resolveClass(
              BridgeConstant.CLASS_USERNAME_PASSWORD_AUTH_FILTER);
      invokeAccessibleMethod(
          http,
          "addFilterBefore",
          new Class<?>[] {Filter.class, Class.class},
          servletJwtFilter,
          usernameFilterClass);

      // 6. Configure OWASP Security Headers & Authorized Requests
      configureSecurityHeadersReflectively(http, customizerClass);
      configureAuthorizedRequestsReflectively(http, customizerClass);

      return invokeAccessibleMethod(http, "build", new Class<?>[0]);
    } catch (final Exception ex) {
      log.error(LogConstant.LOG_UNEXPECTED_EXCEPTION, ex.getMessage(), ex);
      throw new ProxyInvocationException(
          CommonConstant.METHOD_SECURITY_FILTER_CHAIN, ex.getMessage());
    }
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
    final Object entryPointProxy =
        Proxy.newProxyInstance(
            entryPointInterface.getClassLoader(),
            new Class<?>[] {entryPointInterface},
            (proxy, method, args) -> {
              if (Objects.equals(method.getName(), "commence")) {
                authenticationEntryPoint.commence(args[0], args[1], (Exception) args[2]);
              }
              return null;
            });
    final Class<?> deniedHandlerInterface =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_ACCESS_DENIED_HANDLER);
    final Object deniedHandlerProxy =
        Proxy.newProxyInstance(
            deniedHandlerInterface.getClassLoader(),
            new Class<?>[] {deniedHandlerInterface},
            (proxy, method, args) -> {
              if (Objects.equals(method.getName(), "handle")) {
                accessDeniedHandler.handle(args[0], args[1], (Exception) args[2]);
              }
              return null;
            });
    final Object exCustomizer =
        createCustomizerProxy(
            customizerClass,
            configurer -> {
              invokeAccessibleMethod(
                  configurer,
                  "authenticationEntryPoint",
                  new Class<?>[] {entryPointInterface},
                  entryPointProxy);
              invokeAccessibleMethod(
                  configurer,
                  "accessDeniedHandler",
                  new Class<?>[] {deniedHandlerInterface},
                  deniedHandlerProxy);
            });
    invokeAccessibleMethod(http, "exceptionHandling", new Class<?>[] {customizerClass}, exCustomizer);
  }

  /**
   * Reflectively configures OWASP Top 10 HTTP security headers on HttpSecurity.
   *
   * @param http HttpSecurity instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public static void configureSecurityHeadersReflectively(
      final Object http, final Class<?> customizerClass) throws Exception {
    final Object headersCustomizer =
        createCustomizerProxy(
            customizerClass,
            headers -> {
              final Object frameCustomizer =
                  createCustomizerProxy(
                      customizerClass,
                      frame -> {
                        invokeAccessibleMethod(frame, "deny", new Class<?>[0]);
                      });
              invokeAccessibleMethod(
                  headers, "frameOptions", new Class<?>[] {customizerClass}, frameCustomizer);

              final Object cspCustomizer =
                  createCustomizerProxy(
                      customizerClass,
                      csp -> {
                        invokeAccessibleMethod(
                            csp,
                            "policyDirectives",
                            new Class<?>[] {String.class},
                            SecurityConstant.CSP_POLICY);
                      });
              invokeAccessibleMethod(
                  headers, "contentSecurityPolicy", new Class<?>[] {customizerClass}, cspCustomizer);

              final Object permCustomizer =
                  createCustomizerProxy(
                      customizerClass,
                      perm -> {
                        invokeAccessibleMethod(
                            perm,
                            "policy",
                            new Class<?>[] {String.class},
                            SecurityConstant.PERMISSIONS_POLICY);
                      });
              invokeAccessibleMethod(
                  headers, "permissionsPolicy", new Class<?>[] {customizerClass}, permCustomizer);

              final Class<?> refPolicyClass =
                  ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REFERRER_POLICY);
              final Object refPolicyEnum =
                  Enum.valueOf((Class<Enum>) refPolicyClass, "STRICT_ORIGIN_WHEN_CROSS_ORIGIN");
              final Object refCustomizer =
                  createCustomizerProxy(
                      customizerClass,
                      ref -> {
                        invokeAccessibleMethod(
                            ref, "policy", new Class<?>[] {refPolicyClass}, refPolicyEnum);
                      });
              invokeAccessibleMethod(
                  headers, "referrerPolicy", new Class<?>[] {customizerClass}, refCustomizer);

              final Object hstsCustomizer =
                  createCustomizerProxy(
                      customizerClass,
                      hsts -> {
                        invokeAccessibleMethod(
                            hsts, "includeSubDomains", new Class<?>[] {boolean.class}, true);
                        invokeAccessibleMethod(
                            hsts,
                            "maxAgeInSeconds",
                            new Class<?>[] {long.class},
                            SecurityConstant.CORS_MAX_AGE_SECONDS);
                      });
              invokeAccessibleMethod(
                  headers,
                  "httpStrictTransportSecurity",
                  new Class<?>[] {customizerClass},
                  hstsCustomizer);
            });
    invokeAccessibleMethod(http, "headers", new Class<?>[] {customizerClass}, headersCustomizer);
  }

  /**
   * Reflectively configures HTTP request authorization rules on HttpSecurity.
   *
   * @param http HttpSecurity instance
   * @param customizerClass Customizer interface class
   * @throws Exception if reflective configuration fails
   */
  public static void configureAuthorizedRequestsReflectively(
      final Object http, final Class<?> customizerClass) throws Exception {
    final Object authCustomizer =
        createCustomizerProxy(
            customizerClass,
            auth -> {
              final String[] publicPaths =
                  new String[] {
                    SecurityConstant.PATH_API_V1_ALL,
                    SecurityConstant.PATH_SYSTEM_ALL,
                    SecurityConstant.PATH_WS_ALL,
                    SecurityConstant.PATH_ACTUATOR_ALL,
                    SecurityConstant.PATH_SWAGGER_UI,
                    SecurityConstant.PATH_SWAGGER_HTML,
                    SecurityConstant.PATH_API_DOCS,
                    SecurityConstant.PATH_ERROR
                  };
              final Object matcherUrl =
                  invokeAccessibleMethod(
                      auth,
                      "requestMatchers",
                      new Class<?>[] {String[].class},
                      (Object) publicPaths);
              invokeAccessibleMethod(matcherUrl, "permitAll", new Class<?>[0]);

              final Object anyReq = invokeAccessibleMethod(auth, "anyRequest", new Class<?>[0]);
              invokeAccessibleMethod(anyReq, "authenticated", new Class<?>[0]);
            });
    invokeAccessibleMethod(
        http, "authorizeHttpRequests", new Class<?>[] {customizerClass}, authCustomizer);
  }

  /**
   * Invokes a reflective method with accessibility enabled to support package-private DSL builders.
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
    final Method method =
        ReflectionMetadataCacheUtil.resolveMethod(target.getClass(), methodName, paramTypes);
    if (Objects.nonNull(method)) {
      return method.invoke(target, args);
    }
    final Method fallback = target.getClass().getMethod(methodName, paramTypes);
    fallback.setAccessible(true);
    return fallback.invoke(target, args);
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
    return Proxy.newProxyInstance(
        customizerClass.getClassLoader(),
        new Class<?>[] {customizerClass},
        new InvocationHandler() {
          @Override
          public Object invoke(final Object proxy, final Method method, final Object[] args)
              throws Throwable {
            if (Objects.equals(method.getName(), "customize")) {
              callback.customize(args[0]);
              return null;
            }
            if (Objects.equals(method.getName(), "hashCode")) {
              return System.identityHashCode(proxy);
            }
            if (Objects.equals(method.getName(), "equals")) {
              return Objects.equals(System.identityHashCode(proxy), System.identityHashCode(args[0]));
            }
            return null;
          }
        });
  }
}

