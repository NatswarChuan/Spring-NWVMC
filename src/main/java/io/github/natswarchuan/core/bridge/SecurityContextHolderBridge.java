package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge managing Spring Security's {@code SecurityContextHolder} and
 * {@code GrantedAuthority} structures via O(1) cached reflection metadata.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class SecurityContextHolderBridge {

  private SecurityContextHolderBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Dynamically sets authentication in Spring Security SecurityContextHolder via reflection.
   *
   * @param principal authenticated principal
   * @param credentials credentials or {@code null}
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
      final List<Object> springAuthorities = buildGrantedAuthorities(authorities, simpleAuthCtor);

      final Class<?> tokenClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_USERNAME_PASSWORD_AUTH_TOKEN);
      final Constructor<?> ctor = ReflectionMetadataCacheUtil.resolveConstructor(
          tokenClass, Object.class, Object.class, Collection.class);
      final Object auth = ctor.newInstance(principal, credentials, springAuthorities);

      final Object context = getContext();
      if (Objects.isNull(context)) {
        return;
      }
      final Class<?> authInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_AUTHENTICATION);
      final Method setAuthMethod = ReflectionMetadataCacheUtil.resolveMethod(
          context.getClass(), CommonConstant.STR_SET_AUTHENTICATION, authInterface);
      if (Objects.nonNull(setAuthMethod)) {
        setAuthMethod.invoke(context, auth);
      }
    } catch (final Exception ex) {
      log.warn(CommonConstant.STR_REFLECTIVE_SET_AUTHENTICATION_FAILED, ex.getMessage(), ex);
    }
  }

  /**
   * Converts arbitrary authority descriptors into Spring {@code SimpleGrantedAuthority} instances.
   *
   * @param authorities raw authority collection
   * @param simpleAuthCtor cached constructor for {@code SimpleGrantedAuthority(String)}
   * @return instantiated authority list
   * @throws Exception if instantiation fails
   */
  public static List<Object> buildGrantedAuthorities(
      final Collection<?> authorities, final Constructor<?> simpleAuthCtor) throws Exception {
    final List<Object> springAuthorities = new ArrayList<>();
    if (Objects.isNull(authorities)) {
      return springAuthorities;
    }
    for (final Object item : authorities) {
      final String roleName = extractAuthorityString(item);
      if (Objects.nonNull(roleName)) {
        springAuthorities.add(simpleAuthCtor.newInstance(roleName));
      }
    }
    return springAuthorities;
  }

  /**
   * Extracts authority string from arbitrary authority object.
   *
   * @param authorityObj authority instance or string
   * @return authority name or {@code null}
   */
  public static String extractAuthorityString(final Object authorityObj) {
    if (Objects.isNull(authorityObj)) {
      return null;
    }
    if (authorityObj instanceof String str) {
      return str;
    }
    final String resolved = invokeAuthorityGetter(authorityObj);
    if (Objects.nonNull(resolved)) {
      return resolved;
    }
    return authorityObj.toString();
  }

  /**
   * Invokes {@code getAuthority()} reflectively on an arbitrary authority instance when available.
   *
   * @param authorityObj authority instance
   * @return resolved authority text or {@code null}
   */
  public static String invokeAuthorityGetter(final Object authorityObj) {
    try {
      final Method getAuthMethod = ReflectionMetadataCacheUtil.resolveMethod(
          authorityObj.getClass(), CommonConstant.STR_GET_AUTHORITY);
      if (Objects.isNull(getAuthMethod)) {
        return null;
      }
      final Object result = getAuthMethod.invoke(authorityObj);
      if (Objects.isNull(result)) {
        return null;
      }
      return result.toString();
    } catch (final Exception ignored) {
      return null;
    }
  }

  /**
   * Retrieves active SecurityContext object reflectively.
   *
   * @return SecurityContext object or {@code null}
   */
  public static Object getContext() {
    try {
      final Class<?> holderClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SECURITY_CONTEXT_HOLDER);
      if (Objects.isNull(holderClass)) {
        return null;
      }
      final Method getContextMethod =
          ReflectionMetadataCacheUtil.resolveMethod(holderClass, CommonConstant.STR_GET_CONTEXT);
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
      final Method setContextMethod = ReflectionMetadataCacheUtil.resolveMethod(
          holderClass, CommonConstant.STR_SET_CONTEXT, contextClass);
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
          ReflectionMetadataCacheUtil.resolveMethod(holderClass, CommonConstant.STR_CLEAR_CONTEXT);
      if (Objects.nonNull(clearMethod)) {
        clearMethod.invoke(null);
      }
    } catch (final Exception ignored) {
      // Ignored when SecurityContext is not present
    }
  }
}
