package io.github.natswarchuan.core.bridge.handler;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.bridge.TransactionCallback;
import io.github.natswarchuan.exception.ProxyInvocationException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

/**
 * Dynamic invocation handler adapting a framework {@link TransactionCallback} to host Spring
 * {@code TransactionCallback} proxies.
 *
 * @param <T> computation result type
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
@RequiredArgsConstructor
public final class TransactionCallbackHandler<T> implements InvocationHandler {

  private final TransactionCallback<T> callback;

  /**
   * Executes the wrapped transactional callback when {@code doInTransaction} is invoked by the
   * host transaction template.
   *
   * @param proxy dynamic proxy instance
   * @param method invoked interface method
   * @param args method arguments
   * @return callback execution result or proxy identity metadata
   */
  @Override
  public Object invoke(final Object proxy, final Method method, final Object[] args) {
    final String methodName = method.getName();
    if (Objects.equals(methodName, BridgeConstant.METHOD_DO_IN_TRANSACTION)) {
      return executeCallback();
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_HASH_CODE)) {
      return System.identityHashCode(proxy);
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_TO_STRING)) {
      return BridgeConstant.PROXY_TRANSACTION_CALLBACK;
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_EQUALS)) {
      return resolveProxyEquality(proxy, args);
    }
    return null;
  }

  /**
   * Runs the framework transactional callback and preserves {@link RuntimeException} rollback semantics.
   *
   * @return callback result value
   */
  public T executeCallback() {
    try {
      return callback.doInTransaction();
    } catch (final RuntimeException runtimeEx) {
      throw runtimeEx;
    } catch (final Throwable throwable) {
      throw new ProxyInvocationException(
          BridgeConstant.METHOD_DO_IN_TRANSACTION,
          throwable.getMessage()
      );
    }
  }

  /**
   * Checks identity equality for dynamic proxy instances.
   *
   * @param proxy dynamic proxy reference
   * @param args invocation arguments
   * @return {@code true} when arguments refer to the same proxy object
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
}

