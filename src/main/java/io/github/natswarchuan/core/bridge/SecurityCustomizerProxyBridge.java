package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.context.DynamicFilterChain;
import io.github.natswarchuan.common.dto.ReflectiveInvocationRequestDto;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.MethodHandleCacheUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.security.dto.TraceJwtFilterExecutionDto;
import io.github.natswarchuan.module.security.util.SecurityErrorResponseUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletResponse;
import java.io.IOException;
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
   * @param request bundled invocation target, method name, parameter types, and runtime arguments
   * @return invocation result
   * @throws Exception if invocation fails
   */
  public static Object invokeAccessibleMethod(final ReflectiveInvocationRequestDto request)
      throws Exception {
    if (Objects.isNull(request)) {
      return null;
    }
    final Object target = request.getTarget();
    if (Objects.isNull(target)) {
      return null;
    }
    final String methodName = request.getMethodName();
    final java.lang.invoke.MethodHandle handle =
        MethodHandleCacheUtil.resolveMethodHandle(
            target.getClass(), methodName, request.getParamTypes());
    if (Objects.isNull(handle)) {
      return null;
    }
    final Object[] args = request.getArgs();
    try {
      if (Objects.isNull(args)) {
        return handle.invoke(target);
      }
      if (args.length == CommonConstant.ZERO) {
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
        (proxy, method, args) ->
            invokeCustomizerProxy(
                callback,
                ReflectiveInvocationRequestDto.builder()
                    .target(proxy)
                    .methodName(method.getName())
                    .args(args)
                    .build()));
  }

  /**
   * Dispatches method invocations on a dynamic Customizer proxy.
   *
   * @param callback reflective consumer callback
   * @param call bundled proxy target, invoked method name, and arguments
   * @return invocation result
   * @throws Exception if callback execution fails
   */
  public static Object invokeCustomizerProxy(
      final ReflectiveCustomizerCallback callback, final ReflectiveInvocationRequestDto call)
      throws Exception {
    final Object proxy = call.getTarget();
    final String methodName = call.getMethodName();
    final Object[] args = call.getArgs();
    if (Objects.isNull(methodName)) {
      return null;
    }
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(proxy, args);
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(
          proxy, CommonConstant.STR_CUSTOMIZE, methodName);
    }
    if (!Objects.equals(methodName, CommonConstant.STR_CUSTOMIZE)) {
      return null;
    }
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length < CommonConstant.ONE) {
      return null;
    }
    callback.customize(args[CommonConstant.ZERO]);
    return null;
  }

  /**
   * Wraps TraceIdFilter initialization around JWT authentication filter execution if MDC is empty.
   *
   * @param exec bundled TraceIdFilter, JwtAuthenticationFilter, servlet request/response, and chain
   * @throws ServletException on checked non-runtime failure
   */
  public static void executeTraceAndJwtFilter(final TraceJwtFilterExecutionDto exec)
      throws ServletException {
    try {
      if (Objects.isNull(MDC.get(CommonConstant.KEY_TRACE_ID))) {
        exec.getTraceIdFilter()
            .doFilterInternal(
                DynamicServletFilterBridge.wrapRequest(exec.getRequest()),
                DynamicServletFilterBridge.wrapResponse(exec.getResponse()),
                (DynamicFilterChain) (dReq, dRes) -> invokeJwtFilterSafely(exec));
        return;
      }
      invokeJwtFilterSafely(exec);
    } catch (final RuntimeException runtimeEx) {
      throw runtimeEx;
    } catch (final Exception ex) {
      throw new ServletException(ex);
    }
  }

  /**
   * Invokes {@link io.github.natswarchuan.module.security.filter.JwtAuthenticationFilter} and
   * translates filter-stage {@link BaseBusinessException} denials into localized standardized JSON
   * error envelopes while active MDC correlation headers remain intact.
   *
   * @param exec bundled filter and servlet invocation context
   * @throws Exception if downstream execution fails
   */
  public static void invokeJwtFilterSafely(final TraceJwtFilterExecutionDto exec) throws Exception {
    try {
      exec.getJwtFilter().doFilterInternal(exec.getRequest(), exec.getResponse(), exec.getChain());
    } catch (final BaseBusinessException businessEx) {
      handleBusinessExceptionResponse(exec.getResponse(), businessEx);
    }
  }

  /**
   * Serializes a filter-layer {@link BaseBusinessException} into a localized standardized JSON
   * {@link ApiResponse} error envelope.
   *
   * @param res servlet response
   * @param businessEx caught business exception
   * @throws ServletException if response serialization fails
   */
  public static void handleBusinessExceptionResponse(
      final ServletResponse res, final BaseBusinessException businessEx) throws ServletException {
    try {
      final ApiResponse<Void> seedEnvelope =
          ApiResponse.error(businessEx.getErrorCode(), businessEx.getMessage());
      final String jsonBody =
          SecurityErrorResponseUtil.serializeLocalizedError(null, null, seedEnvelope);
      SecurityErrorResponseUtil.writeSerializedErrorResponse(
          res, businessEx.getHttpStatus().value(), jsonBody);
    } catch (final IOException ioEx) {
      throw new ServletException(ioEx);
    }
  }
}

