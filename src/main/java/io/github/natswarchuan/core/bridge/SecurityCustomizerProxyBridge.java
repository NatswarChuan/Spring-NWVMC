package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;

/**
 * Pure Java reflection bridge creating dynamic Spring Security {@code Customizer} proxies and
 * invoking package-private Security configurer DSL methods via cached metadata.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class SecurityCustomizerProxyBridge {

  private SecurityCustomizerProxyBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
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
    final Method method =
        ReflectionMetadataCacheUtil.resolveMethod(target.getClass(), methodName, paramTypes);
    if (Objects.nonNull(method)) {
      method.trySetAccessible();
      return method.invoke(target, args);
    }
    return null;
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
        (proxy, method, args) -> invokeCustomizerProxy(callback, proxy, method, args));
  }

  /**
   * Dispatches method invocations on a dynamic Customizer proxy.
   *
   * @param callback reflective consumer callback
   * @param proxy dynamic proxy instance
   * @param method invoked method
   * @param args invocation arguments
   * @return invocation result
   * @throws Exception if callback execution fails
   */
  public static Object invokeCustomizerProxy(
      final ReflectiveCustomizerCallback callback,
      final Object proxy,
      final Method method,
      final Object[] args)
      throws Exception {
    if (Objects.equals(method.getName(), CommonConstant.STR_CUSTOMIZE)) {
      callback.customize(args[CommonConstant.ZERO]);
      return null;
    }
    if (Objects.equals(method.getName(), CommonConstant.METHOD_HASH_CODE)) {
      return System.identityHashCode(proxy);
    }
    if (Objects.equals(method.getName(), CommonConstant.METHOD_EQUALS)) {
      return Objects.equals(
          System.identityHashCode(proxy), System.identityHashCode(args[CommonConstant.ZERO]));
    }
    return null;
  }
}

