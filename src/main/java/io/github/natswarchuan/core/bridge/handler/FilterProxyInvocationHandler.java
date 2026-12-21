package io.github.natswarchuan.core.bridge.handler;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.bridge.DynamicServletFilterBridge;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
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
    this.handler = Objects.requireNonNull(handler, CommonConstant.STR_HANDLER_CANNOT_BE_NULL);
  }

  @Override
  public Object invoke(final Object proxy, final Method method, final Object[] args)
      throws Throwable {
    if (Objects.isNull(method)) {
      return null;
    }
    final String methodName = method.getName();
    if (Objects.equals(methodName, CommonConstant.STR_DO_FILTER)) {
      invokeDoFilterIfArgsPresent(args);
      return null;
    }
    if (Objects.equals(methodName, CommonConstant.STR_INIT_2)) {
      return null;
    }
    if (Objects.equals(methodName, CommonConstant.STR_DESTROY)) {
      return null;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(proxy, args);
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      final String label =
          CommonConstant.STR_DYNAMIC_SERVLET_FILTER_PROXY
              + this.handler.getClass().getSimpleName()
              + CommonConstant.STR_SYMBOL_11;
      return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(proxy, label, methodName);
    }
    return null;
  }

  /**
   * Wraps raw servlet arguments and forwards {@code doFilter} execution when at least three
   * arguments are provided.
   *
   * @param args invocation arguments
   * @throws Throwable when downstream filter execution fails
   */
  public void invokeDoFilterIfArgsPresent(final Object[] args) throws Throwable {
    if (Objects.isNull(args)) {
      return;
    }
    if (args.length < CommonConstant.THREE) {
      return;
    }
    final DynamicHttpRequest request =
        DynamicServletFilterBridge.wrapRequest(args[CommonConstant.ZERO]);
    final DynamicHttpResponse response =
        DynamicServletFilterBridge.wrapResponse(args[CommonConstant.ONE]);
    final DynamicFilterChain chain = DynamicServletFilterBridge.wrapChain(args[CommonConstant.TWO]);
    this.handler.doFilterInternal(request, response, chain);
  }
}
