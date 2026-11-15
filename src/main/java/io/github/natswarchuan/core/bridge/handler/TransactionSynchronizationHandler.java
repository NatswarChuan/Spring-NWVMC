package io.github.natswarchuan.core.bridge.handler;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

/**
 * Dynamic invocation handler bridging Spring {@code TransactionSynchronization} callbacks without
 * introducing compile-time Spring dependencies into the pure-Java core.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
@RequiredArgsConstructor
public final class TransactionSynchronizationHandler implements InvocationHandler {

  private final Runnable afterCommitTask;

  /**
   * Dispatches reflective calls made by the host transaction manager onto the synchronization
   * proxy, ensuring {@link Object} methods and primitive {@code Ordered#getOrder()} calls never
   * return null.
   *
   * @param proxy dynamic proxy instance
   * @param method invoked interface method
   * @param args method arguments
   * @return method invocation result compatible with target primitive or reference return type
   */
  @Override
  public Object invoke(final Object proxy, final Method method, final Object[] args) {
    final String methodName = method.getName();
    if (Objects.equals(methodName, CommonConstant.STR_AFTER_COMMIT)) {
      afterCommitTask.run();
      return null;
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_GET_ORDER)) {
      return CommonConstant.ZERO;
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_HASH_CODE)) {
      return System.identityHashCode(proxy);
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_TO_STRING)) {
      return BridgeConstant.PROXY_TRANSACTION_SYNCHRONIZATION;
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_EQUALS)) {
      return resolveProxyEquality(proxy, args);
    }
    return resolvePrimitiveDefault(method.getReturnType());
  }

  /**
   * Resolves identity equality when the host stores synchronization instances in collections.
   *
   * @param proxy current dynamic proxy instance
   * @param args invocation arguments
   * @return {@code true} when compared against the exact same proxy reference
   */
  public Boolean resolveProxyEquality(final Object proxy, final Object[] args) {
    if (Objects.isNull(args)) {
      return Boolean.FALSE;
    }
    if (args.length == CommonConstant.ZERO) {
      return Boolean.FALSE;
    }
    return proxy == args[CommonConstant.ZERO];
  }

  /**
   * Supplies non-null default values for unimplemented interface methods returning Java primitives.
   *
   * @param returnType declared method return type
   * @return boxed default primitive value or {@code null} for void/reference types
   */
  public Object resolvePrimitiveDefault(final Class<?> returnType) {
    if (Objects.equals(returnType, boolean.class)) {
      return Boolean.FALSE;
    }
    if (Objects.equals(returnType, int.class)) {
      return CommonConstant.ZERO;
    }
    return null;
  }
}

