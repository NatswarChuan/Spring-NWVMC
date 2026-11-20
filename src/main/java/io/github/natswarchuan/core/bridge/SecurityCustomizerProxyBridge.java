package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.filter.TraceIdFilter;
import io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;
import org.slf4j.MDC;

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
    final java.lang.invoke.MethodHandle handle =
        io.github.natswarchuan.common.util.MethodHandleCacheUtil.resolveMethodHandle(
            target.getClass(), methodName, paramTypes);
    if (Objects.isNull(handle)) {
      return null;
    }
    try {
      if (Objects.isNull(args)) {
        return handle.invoke(target);
      }
      if (args.length == io.github.natswarchuan.common.constant.CommonConstant.ZERO) {
        return handle.invoke(target);
      }
      return handle.asFixedArity().asSpreader(Object[].class, args.length).invoke(target, args);
    } catch (final Exception ex) {
      throw ex;
    } catch (final Error err) {
      throw err;
    } catch (final Throwable ex) {
      final io.github.natswarchuan.exception.ProxyInvocationException wrapped =
          new io.github.natswarchuan.exception.ProxyInvocationException(methodName, ex.getMessage());
      wrapped.initCause(ex);
      throw wrapped;
    }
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

  /**
   * Wraps TraceIdFilter initialization around JWT authentication filter execution if MDC is empty.
   *
   * @param traceIdFilter TraceIdFilter instance
   * @param jwtFilter JwtAuthenticationFilter instance
   * @param req ServletRequest
   * @param res ServletResponse
   * @param chain FilterChain
   * @throws ServletException on checked non-runtime failure
   */
  public static void executeTraceAndJwtFilter(
      final TraceIdFilter traceIdFilter,
      final JwtAuthenticationFilter jwtFilter,
      final ServletRequest req,
      final ServletResponse res,
      final FilterChain chain)
      throws ServletException {
    try {
      if (Objects.isNull(MDC.get(CommonConstant.KEY_TRACE_ID))) {
        traceIdFilter.doFilterInternal(
            DynamicServletFilterBridge.wrapRequest(req),
            DynamicServletFilterBridge.wrapResponse(res),
            (DynamicFilterChain) (dReq, dRes) -> jwtFilter.doFilterInternal(req, res, chain));
        return;
      }
      jwtFilter.doFilterInternal(req, res, chain);
    } catch (final RuntimeException runtimeEx) {
      throw runtimeEx;
    } catch (final Exception ex) {
      throw new ServletException(ex);
    }
  }
}

