package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.context.DynamicHttpRequest;
import io.github.natswarchuan.common.context.DynamicHttpResponse;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * InvocationHandler implementing native servlet Filter interface dynamically.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public class FilterProxyInvocationHandler implements InvocationHandler {

  private final HttpFilterHandler handler;

  /**
   * Initializes handler with target pure Java filter handler.
   *
   * @param handler framework filter handler
   */
  public FilterProxyInvocationHandler(final HttpFilterHandler handler) {
    this.handler = Objects.requireNonNull(handler, "Handler cannot be null");
  }

  @Override
  public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
    final String methodName = method.getName();
    if (Objects.equals(methodName, "doFilter")) {
      if (Objects.nonNull(args)) {
        if (args.length >= 3) {
          final DynamicHttpRequest request = DynamicServletFilterBridge.wrapRequest(args[0]);
          final DynamicHttpResponse response = DynamicServletFilterBridge.wrapResponse(args[1]);
          final DynamicFilterChain chain = DynamicServletFilterBridge.wrapChain(args[2]);
          this.handler.doFilterInternal(request, response, chain);
          return null;
        }
      }
    }
    if (Objects.equals(methodName, "init")) {
      return null;
    }
    if (Objects.equals(methodName, "destroy")) {
      return null;
    }
    if (Objects.equals(methodName, "equals")) {
      return proxy == args[0];
    }
    if (Objects.equals(methodName, "hashCode")) {
      return System.identityHashCode(proxy);
    }
    if (Objects.equals(methodName, "toString")) {
      return "DynamicServletFilterProxy[" + this.handler.getClass().getSimpleName() + "]";
    }
    return null;
  }
}
