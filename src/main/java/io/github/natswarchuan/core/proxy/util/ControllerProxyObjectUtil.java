package io.github.natswarchuan.core.proxy.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ProxyDispatchConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import java.util.Objects;

/**
 * Pure Java utility handling standard {@link Object} methods ({@code toString}, {@code hashCode},
 * {@code equals}) on dynamic controller proxy instances.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class ControllerProxyObjectUtil {

  private ControllerProxyObjectUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Executes standard {@link Object} methods natively without hitting resilience or persistence
   * pipelines.
   *
   * @param proxy dynamic proxy instance
   * @param proxyLabel controller-entity diagnostic label
   * @param methodName invoked method name
   * @return invocation result for {@code toString} or {@code hashCode}
   */
  public static Object invokeStandardDescriptorMethod(
      final Object proxy, final String proxyLabel, final String methodName) {
    if (Objects.equals(methodName, CommonConstant.METHOD_TO_STRING)) {
      return proxyLabel;
    }
    return Integer.valueOf(System.identityHashCode(proxy));
  }

  /**
   * Evaluates reference identity equality for dynamic proxy instances.
   *
   * @param proxy dynamic proxy instance
   * @param args invocation arguments array
   * @return {@code true} if argument 0 is identical reference to {@code proxy}
   */
  public static Boolean invokeProxyEquals(final Object proxy, final Object[] args) {
    if (Objects.isNull(args)) {
      return Boolean.FALSE;
    }
    if (args.length == CommonConstant.ZERO) {
      return Boolean.FALSE;
    }
    return Boolean.valueOf(proxy == args[CommonConstant.ZERO]);
  }

  /**
   * Checks whether {@code method} is truly declared on {@link Object} with matching arity so
   * custom interface methods named {@code equals}/{@code toString}/{@code hashCode} are not hijacked.
   *
   * @param method invoked method descriptor
   * @return {@code true} when {@code java.lang.Object} standard method
   */
  public static boolean isObjectStandardMethod(final java.lang.reflect.Method method) {
    if (Objects.isNull(method)) {
      return false;
    }
    if (!Object.class.equals(method.getDeclaringClass())) {
      return false;
    }
    final String methodName = method.getName();
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return method.getParameterCount() == CommonConstant.ONE;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_HASH_CODE)) {
      return method.getParameterCount() == CommonConstant.ZERO;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_TO_STRING)) {
      return method.getParameterCount() == CommonConstant.ZERO;
    }
    return false;
  }

  /**
   * Checks whether method name matches a standard Java {@link Object} method in O(1) time.
   *
   * @param methodName method name
   * @return {@code true} if {@code toString}, {@code hashCode}, or {@code equals}
   */
  public static boolean isObjectStandardMethod(final String methodName) {
    if (Objects.isNull(methodName)) {
      return false;
    }
    return ProxyDispatchConstant.OBJECT_STANDARD_METHODS.contains(methodName);
  }

  /**
   * Checks whether the method belongs to read-only query family in O(1) time.
   *
   * @param methodName method name
   * @return {@code true} if read method
   */
  public static boolean isReadMethod(final String methodName) {
    if (Objects.isNull(methodName)) {
      return false;
    }
    return ProxyDispatchConstant.READ_CONTROLLER_METHODS.contains(methodName);
  }

  /**
   * Binds proxy method invocation arguments onto the active dispatch thread.
   *
   * @param args invocation argument array
   */
  public static void bindInvocationArgs(final Object[] args) {
    ReflectionCacheConstant.ACTIVE_INVOCATION_ARGS.set(args);
  }

  /** Clears thread-local invocation arguments after proxy dispatch completes. */
  public static void clearInvocationArgs() {
    ReflectionCacheConstant.ACTIVE_INVOCATION_ARGS.remove();
  }

  /**
   * Resolves active proxy invocation arguments or returns an empty object array when unbound.
   *
   * @return invocation arguments array
   */
  public static Object[] resolveInvocationArgs() {
    final Object[] bound = ReflectionCacheConstant.ACTIVE_INVOCATION_ARGS.get();
    if (Objects.isNull(bound)) {
      return ReflectionCacheConstant.EMPTY_OBJECT_ARRAY;
    }
    return bound;
  }
}

