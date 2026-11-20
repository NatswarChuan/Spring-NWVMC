package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import io.github.natswarchuan.module.security.handler.CustomAccessDeniedHandler;
import io.github.natswarchuan.module.security.handler.CustomAuthenticationEntryPoint;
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
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves the current authenticated principal name or subject using O(1) cached reflection.
   *
   * @return principal username, subject, or {@code anonymousUser}
   */
  public static String getCurrentPrincipal() {
    if (!SpringRuntimeBridge.isSpringSecurityPresent()) {
      return BridgeConstant.ANONYMOUS_PRINCIPAL;
    }
    final Object authentication = getAuthenticationObject();
    if (Objects.isNull(authentication)) {
      return BridgeConstant.ANONYMOUS_PRINCIPAL;
    }
    if (isAnonymousAuthentication(authentication)) {
      return BridgeConstant.ANONYMOUS_PRINCIPAL;
    }
    return extractAuthenticatedPrincipalName(authentication);
  }

  /**
   * Checks whether an authentication token represents an unauthenticated anonymous principal.
   *
   * @param authentication raw Authentication object
   * @return {@code true} if assignable to {@code AnonymousAuthenticationToken}
   */
  public static boolean isAnonymousAuthentication(final Object authentication) {
    final Class<?> anonClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_ANONYMOUS_AUTHENTICATION_TOKEN);
    if (Objects.isNull(anonClass)) {
      return false;
    }
    return anonClass.isAssignableFrom(authentication.getClass());
  }

  /**
   * Verifies authenticated state and extracts the principal name string reflectively.
   *
   * @param authentication raw Authentication object
   * @return principal name or {@code anonymousUser}
   */
  public static String extractAuthenticatedPrincipalName(final Object authentication) {
    try {
      final Method isAuthMethod = ReflectionMetadataCacheUtil.resolveMethod(
          authentication.getClass(), CommonConstant.STR_IS_AUTHENTICATED);
      if (Objects.isNull(isAuthMethod)) {
        return BridgeConstant.ANONYMOUS_PRINCIPAL;
      }
      if (!Boolean.TRUE.equals(isAuthMethod.invoke(authentication))) {
        return BridgeConstant.ANONYMOUS_PRINCIPAL;
      }
      final Method getNameMethod = ReflectionMetadataCacheUtil.resolveMethod(
          authentication.getClass(), CommonConstant.STR_GET_NAME);
      if (Objects.isNull(getNameMethod)) {
        return BridgeConstant.ANONYMOUS_PRINCIPAL;
      }
      final Object nameResult = getNameMethod.invoke(authentication);
      if (Objects.nonNull(nameResult)) {
        return nameResult.toString();
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_FAILED_RESOLVING_PRINCIPAL_NAME, ex.getMessage(), ex);
    }
    return BridgeConstant.ANONYMOUS_PRINCIPAL;
  }

  /**
   * Resolves granted authorities / roles of the active authentication using O(1) cached reflection.
   *
   * @return list of authority strings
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
      final Method getAuthoritiesMethod = ReflectionMetadataCacheUtil.resolveMethod(
          authentication.getClass(), CommonConstant.STR_GET_AUTHORITIES);
      if (Objects.isNull(getAuthoritiesMethod)) {
        return Collections.emptyList();
      }
      final Object authoritiesObj = getAuthoritiesMethod.invoke(authentication);
      if (authoritiesObj instanceof Collection<?> authCollection) {
        return extractAuthorityStrings(authCollection);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_FAILED_RESOLVING_AUTHORITIES, ex.getMessage(), ex);
    }
    return Collections.emptyList();
  }

  /**
   * Maps a collection of raw authority objects to an immutable list of strings.
   *
   * @param authCollection raw authority objects
   * @return unmodifiable list of authority names
   */
  public static List<String> extractAuthorityStrings(final Collection<?> authCollection) {
    final List<String> result = new ArrayList<>(authCollection.size());
    for (final Object auth : authCollection) {
      final String authorityString = extractAuthorityString(auth);
      if (Objects.nonNull(authorityString)) {
        result.add(authorityString);
      }
    }
    return Collections.unmodifiableList(result);
  }

  /**
   * Checks if current execution context has an authenticated non-anonymous user.
   *
   * @return {@code true} if authenticated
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
   * @return Authentication instance or {@code null}
   */
  public static Object getAuthenticationObject() {
    try {
      final Object context = getContext();
      if (Objects.isNull(context)) {
        return null;
      }
      final Method getAuthenticationMethod = ReflectionMetadataCacheUtil.resolveMethod(
          context.getClass(), CommonConstant.STR_GET_AUTHENTICATION);
      if (Objects.isNull(getAuthenticationMethod)) {
        return null;
      }
      return getAuthenticationMethod.invoke(context);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_COULD_NOT_RESOLVE_AUTHENTICATION_REF, ex.getMessage(), ex);
      return null;
    }
  }

  /**
   * Delegates authentication injection to {@link SecurityContextHolderBridge}.
   *
   * @param principal authenticated principal
   * @param credentials credentials or {@code null}
   * @param authorities collection of granted authorities
   */
  public static void setAuthentication(
      final Object principal, final Object credentials, final Collection<?> authorities) {
    SecurityContextHolderBridge.setAuthentication(principal, credentials, authorities);
  }

  /**
   * Extracts authority string from arbitrary authority object.
   *
   * @param authorityObj authority instance or string
   * @return authority name or {@code null}
   */
  public static String extractAuthorityString(final Object authorityObj) {
    return SecurityContextHolderBridge.extractAuthorityString(authorityObj);
  }

  /**
   * Retrieves active SecurityContext object reflectively.
   *
   * @return SecurityContext object or {@code null}
   */
  public static Object getContext() {
    return SecurityContextHolderBridge.getContext();
  }

  /**
   * Sets active SecurityContext object reflectively.
   *
   * @param context SecurityContext instance
   */
  public static void setContext(final Object context) {
    SecurityContextHolderBridge.setContext(context);
  }

  /** Clears active SecurityContextHolder reflectively. */
  public static void clearContext() {
    SecurityContextHolderBridge.clearContext();
  }

  /**
   * Delegates CORS configuration source initialization to {@link SecurityFilterChainBridge}.
   *
   * @return configured CorsConfigurationSource instance
   */
  public static Object createCorsConfigurationSource() {
    return SecurityFilterChainBridge.createCorsConfigurationSource();
  }

  /**
   * Delegates stateless SecurityFilterChain building to {@link SecurityFilterChainBridge}.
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
    return SecurityFilterChainBridge.buildSecurityFilterChain(
        http,
        corsConfigurationSource,
        jwtAuthenticationFilter,
        authenticationEntryPoint,
        accessDeniedHandler);
  }

  /**
   * Invokes an accessible method reflectively via {@link SecurityFilterChainBridge}.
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
    return SecurityFilterChainBridge.invokeAccessibleMethod(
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
    return SecurityFilterChainBridge.createCustomizerProxy(customizerClass, callback);
  }
}
