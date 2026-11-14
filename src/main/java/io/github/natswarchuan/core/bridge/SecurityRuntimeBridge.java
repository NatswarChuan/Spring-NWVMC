package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge to host security runtime context, backed by {@link
 * ReflectionMetadataCacheUtil}.
 *
 * <p>Enables framework audit, masking, RBAC policies, CORS configuration, and stateless security
 * filter chains to operate dynamically without compile-time Spring Security imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public final class SecurityRuntimeBridge {

  private SecurityRuntimeBridge() {
    // Utility class - prevent instantiation
  }

  /**
   * Resolves the current authenticated principal name or subject using O(1) cached reflection.
   *
   * @return principal username, subject, or "anonymousUser"
   */
  public static String getCurrentPrincipal() {
    if (!SpringRuntimeBridge.isSpringSecurityPresent()) {
      return BridgeConstant.ANONYMOUS_PRINCIPAL;
    }
    final Object authentication = getAuthenticationObject();
    if (Objects.isNull(authentication)) {
      return BridgeConstant.ANONYMOUS_PRINCIPAL;
    }
    try {
      final Class<?> anonClass =
          ReflectionMetadataCacheUtil.resolveClass(
              BridgeConstant.CLASS_ANONYMOUS_AUTHENTICATION_TOKEN);
      if (Objects.nonNull(anonClass)) {
        if (anonClass.isAssignableFrom(authentication.getClass())) {
          return BridgeConstant.ANONYMOUS_PRINCIPAL;
        }
      }
      final Method isAuthMethod =
          ReflectionMetadataCacheUtil.resolveMethod(authentication.getClass(), "isAuthenticated");
      if (Objects.isNull(isAuthMethod)) {
        return BridgeConstant.ANONYMOUS_PRINCIPAL;
      }
      final Object isAuth = isAuthMethod.invoke(authentication);
      if (!Boolean.TRUE.equals(isAuth)) {
        return BridgeConstant.ANONYMOUS_PRINCIPAL;
      }
      final Method getNameMethod =
          ReflectionMetadataCacheUtil.resolveMethod(authentication.getClass(), "getName");
      if (Objects.isNull(getNameMethod)) {
        return BridgeConstant.ANONYMOUS_PRINCIPAL;
      }
      final Object nameResult = getNameMethod.invoke(authentication);
      if (Objects.nonNull(nameResult)) {
        return nameResult.toString();
      }
    } catch (final Exception ex) {
      log.debug("Failed resolving principal name: {}", ex.getMessage());
    }
    return BridgeConstant.ANONYMOUS_PRINCIPAL;
  }

  /**
   * Resolves granted authorities / roles of the active authentication using O(1) cached reflection.
   *
   * @return list of authority strings (e.g. ["ROLE_ADMIN", "SCOPE_READ"])
   */
  public static List<String> getCurrentAuthorities() {
    if (!SpringRuntimeBridge.isSpringSecurityPresent()) {
      return Collections.emptyList();
    }
    final Object authentication = getAuthenticationObject();
    if (Objects.isNull(authentication)) {
      return Collections.emptyList();
    }
    try {
      final Method getAuthoritiesMethod =
          ReflectionMetadataCacheUtil.resolveMethod(authentication.getClass(), "getAuthorities");
      if (Objects.isNull(getAuthoritiesMethod)) {
        return Collections.emptyList();
      }
      final Object authoritiesObj = getAuthoritiesMethod.invoke(authentication);
      if (authoritiesObj instanceof Collection<?> authCollection) {
        final List<String> result = new ArrayList<>(authCollection.size());
        for (final Object auth : authCollection) {
          final String authorityString = extractAuthorityString(auth);
          if (Objects.nonNull(authorityString)) {
            result.add(authorityString);
          }
        }
        return Collections.unmodifiableList(result);
      }
    } catch (final Exception ex) {
      log.debug("Failed resolving authorities: {}", ex.getMessage());
    }
    return Collections.emptyList();
  }

  /**
   * Checks if current execution context has an authenticated non-anonymous user.
   *
   * @return true if authenticated
   */
  public static boolean isAuthenticated() {
    final String principal = getCurrentPrincipal();
    if (Objects.isNull(principal)) {
      return false;
    }
    return !Objects.equals(principal, BridgeConstant.ANONYMOUS_PRINCIPAL);
  }

  /**
   * Retrieves the raw Spring Security Authentication object reflectively.
   *
   * @return Authentication instance or null
   */
  public static Object getAuthenticationObject() {
    try {
      final Object context = getContext();
      if (Objects.isNull(context)) {
        return null;
      }
      final Method getAuthenticationMethod =
          ReflectionMetadataCacheUtil.resolveMethod(context.getClass(), "getAuthentication");
      if (Objects.isNull(getAuthenticationMethod)) {
        return null;
      }
      return getAuthenticationMethod.invoke(context);
    } catch (final Exception ex) {
      log.debug("Could not resolve Authentication reflectively: {}", ex.getMessage());
      return null;
    }
  }

  /**
   * Dynamically sets authentication in Spring Security SecurityContextHolder via reflection.
   *
   * @param principal authenticated principal
   * @param credentials credentials or null
   * @param authorities collection of granted authorities
   */
  public static void setAuthentication(
      final Object principal, final Object credentials, final Collection<?> authorities) {
    if (!SpringRuntimeBridge.isSpringSecurityPresent()) {
      return;
    }
    try {
      final Class<?> simpleAuthClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SIMPLE_GRANTED_AUTHORITY);
      final Constructor<?> simpleAuthCtor =
          ReflectionMetadataCacheUtil.resolveConstructor(simpleAuthClass, String.class);

      final List<Object> springAuthorities = new ArrayList<>();
      if (Objects.nonNull(authorities)) {
        for (final Object item : authorities) {
          final String roleName = extractAuthorityString(item);
          if (Objects.nonNull(roleName)) {
            springAuthorities.add(simpleAuthCtor.newInstance(roleName));
          }
        }
      }

      final Class<?> tokenClass =
          ReflectionMetadataCacheUtil.resolveClass(
              BridgeConstant.CLASS_USERNAME_PASSWORD_AUTH_TOKEN);
      final Constructor<?> ctor =
          ReflectionMetadataCacheUtil.resolveConstructor(
              tokenClass, Object.class, Object.class, Collection.class);
      final Object auth = ctor.newInstance(principal, credentials, springAuthorities);

      final Object context = getContext();
      if (Objects.isNull(context)) {
        return;
      }
      final Class<?> authInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_AUTHENTICATION);
      final Method setAuthMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              context.getClass(), "setAuthentication", authInterface);
      if (Objects.nonNull(setAuthMethod)) {
        setAuthMethod.invoke(context, auth);
      }
    } catch (final Exception ex) {
      log.warn("Reflective setAuthentication failed: {}", ex.getMessage(), ex);
    }
  }

  /**
   * Extracts authority string from arbitrary authority object.
   *
   * @param authorityObj authority instance or string
   * @return authority name or null
   */
  public static String extractAuthorityString(final Object authorityObj) {
    if (Objects.isNull(authorityObj)) {
      return null;
    }
    if (authorityObj instanceof String str) {
      return str;
    }
    try {
      final Method getAuthMethod =
          ReflectionMetadataCacheUtil.resolveMethod(authorityObj.getClass(), "getAuthority");
      if (Objects.nonNull(getAuthMethod)) {
        final Object result = getAuthMethod.invoke(authorityObj);
        if (Objects.nonNull(result)) {
          return result.toString();
        }
      }
    } catch (final Exception ignored) {
      return authorityObj.toString();
    }
    return authorityObj.toString();
  }

  /**
   * Retrieves active SecurityContext object reflectively.
   *
   * @return SecurityContext object or null
   */
  public static Object getContext() {
    try {
      final Class<?> holderClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SECURITY_CONTEXT_HOLDER);
      if (Objects.isNull(holderClass)) {
        return null;
      }
      final Method getContextMethod =
          ReflectionMetadataCacheUtil.resolveMethod(holderClass, "getContext");
      if (Objects.isNull(getContextMethod)) {
        return null;
      }
      return getContextMethod.invoke(null);
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Sets active SecurityContext object reflectively.
   *
   * @param context SecurityContext instance
   */
  public static void setContext(final Object context) {
    if (Objects.isNull(context)) {
      return;
    }
    try {
      final Class<?> holderClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SECURITY_CONTEXT_HOLDER);
      final Class<?> contextClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SECURITY_CONTEXT);
      final Method setContextMethod =
          ReflectionMetadataCacheUtil.resolveMethod(holderClass, "setContext", contextClass);
      if (Objects.nonNull(setContextMethod)) {
        setContextMethod.invoke(null, context);
      }
    } catch (final Exception ignored) {
      // Ignored when SecurityContext is not present
    }
  }

  /** Clears active SecurityContextHolder reflectively. */
  public static void clearContext() {
    try {
      final Class<?> holderClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SECURITY_CONTEXT_HOLDER);
      if (Objects.isNull(holderClass)) {
        return;
      }
      final Method clearMethod =
          ReflectionMetadataCacheUtil.resolveMethod(holderClass, "clearContext");
      if (Objects.nonNull(clearMethod)) {
        clearMethod.invoke(null);
      }
    } catch (final Exception ignored) {
      // Ignored when SecurityContext is not present
    }
  }

  /**
   * Delegates CORS configuration source initialization to {@link SecurityFilterChainBridgeHelper}.
   *
   * @return configured CorsConfigurationSource instance
   */
  public static Object createCorsConfigurationSource() {
    return SecurityFilterChainBridgeHelper.createCorsConfigurationSource();
  }

  /**
   * Delegates stateless SecurityFilterChain building to {@link SecurityFilterChainBridgeHelper}.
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
    return SecurityFilterChainBridgeHelper.buildSecurityFilterChain(
        http,
        corsConfigurationSource,
        jwtAuthenticationFilter,
        authenticationEntryPoint,
        accessDeniedHandler);
  }

  /**
   * Invokes an accessible method reflectively via {@link SecurityFilterChainBridgeHelper}.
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
    return SecurityFilterChainBridgeHelper.invokeAccessibleMethod(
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
    return SecurityFilterChainBridgeHelper.createCustomizerProxy(customizerClass, callback);
  }
}
