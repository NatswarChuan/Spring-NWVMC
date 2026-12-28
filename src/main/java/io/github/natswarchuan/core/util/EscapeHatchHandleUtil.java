package io.github.natswarchuan.core.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.MethodHandleConstant;
import io.github.natswarchuan.common.util.MethodHandleCacheUtil;
import io.github.natswarchuan.common.util.PropertyDescriptorCacheUtil;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java stateless utility resolving and invoking cached {@link MethodHandle} instances for
 * Escape Hatch {@code default} interface methods and {@code @ServiceOverride} targets.
 *
 * @author NatswarChuan
 * @version 0.1.1
 * @since 2026-12-03
 */
@Slf4j
public final class EscapeHatchHandleUtil {

  private EscapeHatchHandleUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Resolves and caches an unbound {@link MethodHandle} for a Java interface {@code default}
   * method using {@link MethodHandles#privateLookupIn}.
   *
   * @param defaultMethod concrete default interface method
   * @return cached unbound special {@link MethodHandle}, or {@code null} on failure
   */
  public static MethodHandle resolveDefaultMethodHandle(final Method defaultMethod) {
    if (Objects.isNull(defaultMethod)) {
      return null;
    }
    final Class<?> declaringClass = defaultMethod.getDeclaringClass();
    final String cacheKey =
        PropertyDescriptorCacheUtil.buildSignatureKey(
            declaringClass,
            MethodHandleConstant.KEY_PREFIX_DEFAULT_METHOD + defaultMethod.getName(),
            defaultMethod.getParameterTypes());
    final MethodHandle cached = MethodHandleConstant.DEFAULT_METHOD_HANDLE_CACHE.get(cacheKey);
    if (Objects.nonNull(cached)) {
      return cached;
    }
    return createAndCacheDefaultHandle(declaringClass, defaultMethod, cacheKey);
  }

  /**
   * Unreflects and caches an interface special {@link MethodHandle} upon lookup cache miss.
   *
   * @param declaringClass interface declaring the default method
   * @param defaultMethod concrete default interface method
   * @param cacheKey computed signature lookup key
   * @return cached {@link MethodHandle}, or {@code null} when restricted
   */
  public static MethodHandle createAndCacheDefaultHandle(
      final Class<?> declaringClass, final Method defaultMethod, final String cacheKey) {
    try {
      final MethodHandles.Lookup lookup =
          MethodHandles.privateLookupIn(declaringClass, MethodHandles.lookup());
      final MethodHandle handle = lookup.unreflectSpecial(defaultMethod, declaringClass);
      final MethodHandle existing =
          MethodHandleConstant.DEFAULT_METHOD_HANDLE_CACHE.putIfAbsent(cacheKey, handle);
      if (Objects.nonNull(existing)) {
        return existing;
      }
      return handle;
    } catch (final Exception ex) {
      log.debug(
          MethodHandleConstant.LOG_METHOD_HANDLE_FALLBACK,
          defaultMethod.getName(),
          ex.getMessage(),
          ex);
      return null;
    }
  }

  /**
   * Executes a pre-bound {@link MethodHandle} handling null and zero-length argument arrays cleanly.
   *
   * @param boundHandle bound method handle
   * @param args invocation arguments
   * @return raw invocation return value
   * @throws Throwable propagated directly from target implementation
   */
  public static Object executeBoundHandle(final MethodHandle boundHandle, final Object[] args)
      throws Throwable {
    if (Objects.isNull(args)) {
      return boundHandle.invokeWithArguments();
    }
    if (args.length == CommonConstant.ZERO) {
      return boundHandle.invokeWithArguments();
    }
    return boundHandle.invokeWithArguments(args);
  }

  /**
   * Executes an unreflected instance {@link MethodHandle} against {@code targetBean} safely.
   *
   * @param handle cached instance method handle
   * @param targetBean resolved Spring service bean instance
   * @param args invocation arguments
   * @return raw return value
   * @throws Throwable propagated directly from the custom service bean method
   */
  public static Object invokeTargetMethodHandle(
      final MethodHandle handle, final Object targetBean, final Object[] args) throws Throwable {
    if (Objects.isNull(args)) {
      return handle.invoke(targetBean);
    }
    if (args.length == CommonConstant.ZERO) {
      return handle.invoke(targetBean);
    }
    if (args.length == CommonConstant.ONE) {
      return handle.invoke(targetBean, args[CommonConstant.ZERO]);
    }
    return handle.asSpreader(Object[].class, args.length).invoke(targetBean, args);
  }

  /**
   * Scans public methods on {@code targetClass} for the first non-static, non-bridge signature
   * compatible with {@code targetMethodName} and {@code invokedParams}.
   *
   * @param targetClass override bean class
   * @param targetMethodName expected method name
   * @param invokedParams invoked controller method parameter types
   * @return resolved {@link MethodHandle}, or {@code null} if not found
   */
  public static MethodHandle findCompatibleOverrideHandle(
      final Class<?> targetClass,
      final String targetMethodName,
      final Class<?>[] invokedParams) {
    for (final Method candidate : targetClass.getMethods()) {
      if (EscapeHatchResolutionUtil.isCompatibleOverrideCandidate(
          candidate, targetMethodName, invokedParams)) {
        return MethodHandleCacheUtil.createUnreflectedMethodHandle(candidate);
      }
    }
    return null;
  }

  /**
   * Legacy arity-only overload retained for binary compatibility.
   *
   * @deprecated prefer {@link #findCompatibleOverrideHandle(Class, String, Class[])}
   */
  @Deprecated(since = "0.1.6", forRemoval = true)
  public static MethodHandle findCompatibleOverrideHandle(
      final Class<?> targetClass, final String targetMethodName, final int arity) {
    for (final Method candidate : targetClass.getMethods()) {
      if (EscapeHatchResolutionUtil.isCompatibleOverrideCandidate(
          candidate, targetMethodName, arity)) {
        return MethodHandleCacheUtil.createUnreflectedMethodHandle(candidate);
      }
    }
    return null;
  }
}
