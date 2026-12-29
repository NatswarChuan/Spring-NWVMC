package io.github.natswarchuan.core.proxy.handler;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.core.proxy.dto.ProxyGuardContextDto;
import io.github.natswarchuan.core.proxy.dto.ProxyProtectedInvocationDto;
import io.github.natswarchuan.core.proxy.dto.ProxyThreadLocalSnapshotDto;
import io.github.natswarchuan.core.proxy.helper.ProxyInvocationDependenciesHelper;
import io.github.natswarchuan.core.proxy.util.ControllerProxyEscapeUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxySpecialRouteUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyTelemetryUtil;
import io.github.natswarchuan.core.proxy.util.ProxyThreadLocalContextUtil;
import io.github.natswarchuan.core.util.EscapeHatchResolutionUtil;
import io.github.natswarchuan.exception.ProxyInvocationException;
import io.github.resilience4j.retry.Retry;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Dynamic {@link InvocationHandler} powering all proxy controller interfaces across CRUD, {@code
 * default} overrides, {@code @ServiceOverride}, {@code @CustomEndpoint}, {@code @CustomQuery}, AI,
 * and SSE pipelines under a unified security, resilience, masking, and metrics envelope.
 *
 * @param <E> entity type associated with this controller proxy
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-06
 */
@Slf4j
@RequiredArgsConstructor
public class ControllerProxyInvocationHandler<E> implements InvocationHandler {

  private final Class<?> controllerInterface;
  private final Class<E> entityClass;
  private final ProxyInvocationDependenciesHelper deps;

  /**
   * Returns the underlying managed entity class.
   *
   * @return entity class
   */
  public Class<E> getEntityClass() {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_GET_ENTITY_CLASS);
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_GET_ENTITY_CLASS);
    return entityClass;
  }

  /**
   * Returns the dynamic proxy controller interface class.
   *
   * @return controller interface class
   */
  public Class<?> getControllerInterface() {
    return controllerInterface;
  }

  /** {@inheritDoc} */
  @Override
  public Object invoke(final Object proxy, final Method method, final Object[] args)
      throws Throwable {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_INVOKE);
    try {
      final String methodName = method.getName();
      if (ControllerProxyObjectUtil.isObjectStandardMethod(method)) {
        return handleObjectStandardMethod(proxy, methodName, args);
      }
      return invokeProtectedOperation(
          ProxyProtectedInvocationDto.builder()
              .proxy(proxy)
              .method(method)
              .methodName(methodName)
              .args(args)
              .build());
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_INVOKE);
    }
  }

  /**
   * Executes protected proxy dispatch without a proxy target instance (legacy test entry).
   *
   * @param method invoked method descriptor
   * @param methodName simple invoked method name
   * @param args invocation arguments
   * @param <R> expected execution response type
   * @param <A> invocation argument element type
   * @return execution response
   * @throws Throwable when execution fails
   */
  public <R, A> R invokeProtectedOperation(
      final Method method, final String methodName, final A[] args) throws Throwable {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_PROTECTED_DISPATCH);
    try {
      return invokeProtectedOperation(
          ProxyProtectedInvocationDto.builder()
              .method(method)
              .methodName(methodName)
              .args(args)
              .build());
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_PROTECTED_DISPATCH);
    }
  }

  /**
   * Executes unified security, resilience, datasource routing, masking, and metrics pipeline.
   *
   * @param request encapsulated proxy invocation context
   * @param <R> expected execution response type
   * @return processed response payload
   * @throws Throwable propagated execution error
   */
  public <R> R invokeProtectedOperation(final ProxyProtectedInvocationDto request)
      throws Throwable {
    final ProxyThreadLocalSnapshotDto snapshot =
        ProxyThreadLocalContextUtil.bindAndCapturePrevious(
            controllerInterface, request.getMethod(), request.getArgs());
    log.debug(
        LogConstant.START_ENTITY_OPERATION,
        request.getMethodName(),
        entityClass.getSimpleName(),
        controllerInterface);
    ProxyGuardContextDto guards = null;
    try {
      guards = ControllerProxyTelemetryUtil.prepareProtectedGuards(entityClass, request, deps);
      final R result = executeWithRetryIfConfigured(request, guards.getRetry());
      return ControllerProxyTelemetryUtil.finalizeGuardSuccess(guards, result, deps);
    } catch (final Throwable ex) {
      ControllerProxyTelemetryUtil.recordGuardFailure(guards, ex, deps);
      throw ex;
    } finally {
      ProxyThreadLocalContextUtil.restorePrevious(snapshot);
      log.debug(
          LogConstant.FINISH_ENTITY_OPERATION,
          request.getMethodName(),
          entityClass.getSimpleName());
    }
  }

  /**
   * Dispatches standard operations without a proxy reference (legacy test compatibility).
   *
   * @param method target method descriptor
   * @param methodName simple method name
   * @param args method arguments
   * @param <R> expected response type
   * @param <A> argument element type
   * @return response payload
   * @throws Throwable when execution fails
   */
  public <R, A> R executeOperation(
      final Method method, final String methodName, final A[] args) throws Throwable {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_EXECUTE_OPERATION);
    try {
      return executeOperation(
          ProxyProtectedInvocationDto.builder()
              .method(method)
              .methodName(methodName)
              .args(args)
              .build());
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_EXECUTE_OPERATION);
    }
  }

  /**
   * Dispatches Escape Hatch overrides, special routes, actions, or standard CRUD pipelines.
   *
   * @param request encapsulated proxy invocation context
   * @param <R> expected response type
   * @return response payload
   * @throws Throwable when override bean or service execution fails
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <R> R executeOperation(final ProxyProtectedInvocationDto request) throws Throwable {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_EXECUTE_OPERATION);
    try {
      final Method defaultOverride =
          EscapeHatchResolutionUtil.resolveEffectiveDefaultMethod(
              controllerInterface, request.getMethod());
      if (Objects.nonNull(defaultOverride)) {
        return (R)
            ControllerProxyEscapeUtil.dispatchDefaultOverride(
                io.github.natswarchuan.core.proxy.dto.ProxyRouteDispatchContextDto.builder()
                    .proxy(request.getProxy()).method(defaultOverride)
                    .args(request.getArgs()).deps(deps).build());
      }
      if (EscapeHatchResolutionUtil.shouldRouteAsSpecialRoute(
          controllerInterface, request.getMethod())) {
        return (R)
            ControllerProxySpecialRouteUtil.tryDispatchSpecialRoute(
                io.github.natswarchuan.core.proxy.dto.ProxyRouteDispatchContextDto.builder()
                    .entityClass(entityClass).method(request.getMethod())
                    .args(request.getArgs()).deps(deps).build());
      }
      if (Objects.nonNull(
          EscapeHatchResolutionUtil.resolveActiveServiceOverride(
              controllerInterface, request.getMethod()))) {
        return (R)
            ControllerProxyEscapeUtil.dispatchServiceOverride(
                request.getMethod(), request.getArgs(), deps);
      }
      return (R)
          ControllerProxyEscapeUtil.dispatchBusinessOrCrud(
              entityClass, request.getMethod(), deps);
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_EXECUTE_OPERATION);
    }
  }

  /**
   * Handles standard Java {@link Object} methods for the proxy instance.
   *
   * @param proxy active dynamic proxy instance
   * @param methodName standard Object method name
   * @param args invocation arguments
   * @param <P> proxy instance type
   * @param <A> argument element type
   * @param <R> expected return type
   * @return standard Object method result
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <P, A, R> R handleObjectStandardMethod(
      final P proxy, final String methodName, final A[] args) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_HANDLE_OBJECT_METHOD);
    try {
      if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
        return ControllerProxyEscapeUtil.handleObjectEquals(proxy, args);
      }
      final String label =
          ControllerProxyEscapeUtil.buildProxyLabel(controllerInterface, entityClass);
      return (R) ControllerProxyObjectUtil.invokeStandardDescriptorMethod(proxy, label, methodName);
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_HANDLE_OBJECT_METHOD);
    }
  }

  /**
   * Executes target operation wrapped with Resilience4j retry policy when configured.
   *
   * @param request encapsulated proxy invocation context
   * @param retry resolved Resilience4j retry or {@code null}
   * @param <R> expected execution response type
   * @return raw invocation result
   * @throws Throwable when execution fails
   */
  public <R> R executeWithRetryIfConfigured(
      final ProxyProtectedInvocationDto request, final Retry retry) throws Throwable {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_EXECUTE_RETRY);
    try {
      if (Objects.isNull(deps.getRetryHelper())) {
        return executeOperation(request);
      }
      if (Objects.isNull(retry)) {
        return executeOperation(request);
      }
      return deps.getRetryHelper().executeWithRetry(retry, () -> invokeForRetry(request));
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_EXECUTE_RETRY);
    }
  }

  /**
   * Executes a single retry attempt wrapping checked exceptions while preserving root cause.
   *
   * @param request encapsulated proxy invocation context
   * @param <R> expected execution response type
   * @return raw execution result
   * @throws ProxyInvocationException when target execution raises a checked exception
   */
  public <R> R invokeForRetry(final ProxyProtectedInvocationDto request) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_PROXY_INVOKE_RETRY);
    try {
      return executeOperation(request);
    } catch (final Error err) {
      throw err;
    } catch (final RuntimeException ex) {
      throw ex;
    } catch (final Throwable t) {
      throw new ProxyInvocationException(request.getMethodName(), t);
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_PROXY_INVOKE_RETRY);
    }
  }
}
