package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.core.annotation.CustomEndpoint;
import io.github.natswarchuan.common.constant.CustomEndpointConstant;
import io.github.natswarchuan.exception.custom.CustomEndpointInvocationException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;

/**
 * Helper component executing declarative custom endpoint invocations dynamically.
 *
 * <p>Resolves the target Spring bean, locates the matching method, invokes it with
 * the supplied arguments, and normalizes the return value into a {@link ResponseEntity}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class CustomEndpointInvokerHelper {

  private final RuntimeContext frameworkContext;

  /**
   * Dispatches execution of a custom endpoint method to its designated delegate Spring bean.
   *
   * @param method controller interface method descriptor
   * @param args invocation arguments
   * @return normalized HTTP response entity
   */
  public Object invokeCustomEndpoint(final Method method, final Object[] args) {
    Objects.requireNonNull(method);
    final CustomEndpoint annotation = method.getAnnotation(CustomEndpoint.class);
    if (Objects.isNull(annotation)) {
      throw new CustomEndpointInvocationException(
          StandardHttpStatus.INTERNAL_SERVER_ERROR,
          CustomEndpointConstant.ERR_DELEGATE_INVOCATION_FAILED,
          "Missing CustomEndpoint annotation"
      );
    }

    final Object targetBean = resolveDelegateBean(annotation.delegateBean());
    final String targetMethodName = resolveTargetMethodName(method, annotation);
    final int argumentCount = resolveArgumentCount(args);
    final Method targetMethod = findMatchingMethod(targetBean, targetMethodName, argumentCount);

    log.info(
        CustomEndpointConstant.LOG_START_CUSTOM_ENDPOINT,
        annotation.path(),
        annotation.httpMethod(),
        annotation.delegateBean(),
        targetMethodName
    );

    final Object rawResult = executeReflectiveInvocation(targetBean, targetMethod, args);
    log.info(CustomEndpointConstant.LOG_FINISH_CUSTOM_ENDPOINT, annotation.path(), targetMethodName);
    return packageInvocationResult(rawResult);
  }

  /**
   * Resolves the target delegate Spring bean from the application context.
   *
   * @param beanName Spring bean identifier
   * @return resolved bean instance
   */
  public Object resolveDelegateBean(final String beanName) {
    if (Objects.isNull(beanName)) {
      throw new CustomEndpointInvocationException(
          StandardHttpStatus.INTERNAL_SERVER_ERROR,
          CustomEndpointConstant.ERR_DELEGATE_BEAN_NOT_FOUND,
          "Delegate bean name cannot be null"
      );
    }
    final String trimmedName = beanName.trim();
    if (trimmedName.isEmpty()) {
      throw new CustomEndpointInvocationException(
          StandardHttpStatus.INTERNAL_SERVER_ERROR,
          CustomEndpointConstant.ERR_DELEGATE_BEAN_NOT_FOUND,
          "Delegate bean name is empty"
      );
    }
    if (Objects.isNull(frameworkContext)) {
      throw new CustomEndpointInvocationException(
          StandardHttpStatus.NOT_FOUND,
          CustomEndpointConstant.ERR_DELEGATE_BEAN_NOT_FOUND,
          "Target delegate bean not found in ApplicationContext: " + trimmedName
      );
    }
    if (!frameworkContext.containsBean(trimmedName)) {
      throw new CustomEndpointInvocationException(
          StandardHttpStatus.NOT_FOUND,
          CustomEndpointConstant.ERR_DELEGATE_BEAN_NOT_FOUND,
          "Target delegate bean not found in ApplicationContext: " + trimmedName
      );
    }
    return frameworkContext.getBean(trimmedName);
  }

  /**
   * Resolves the method name to invoke on the target delegate bean.
   *
   * @param interfaceMethod controller interface method descriptor
   * @param annotation CustomEndpoint annotation instance
   * @return resolved target method name
   */
  public String resolveTargetMethodName(final Method interfaceMethod, final CustomEndpoint annotation) {
    final String declaredMethod = annotation.delegateMethod().trim();
    if (declaredMethod.isEmpty()) {
      return interfaceMethod.getName();
    }
    return declaredMethod;
  }

  /**
   * Resolves the count of arguments safely handling null arrays.
   *
   * @param args array of arguments
   * @return total argument count
   */
  public int resolveArgumentCount(final Object[] args) {
    if (Objects.isNull(args)) {
      return CommonConstant.ZERO;
    }
    return args.length;
  }

  /**
   * Locates a matching public method on the target bean by name and parameter count.
   *
   * @param targetBean target Spring bean instance
   * @param methodName target method name
   * @param paramCount expected parameter count
   * @return matching method descriptor
   */
  public Method findMatchingMethod(final Object targetBean, final String methodName, final int paramCount) {
    Objects.requireNonNull(targetBean);
    final Method[] candidateMethods = targetBean.getClass().getMethods();
    for (final Method candidate : candidateMethods) {
      if (isMethodSignatureMatching(candidate, methodName, paramCount)) {
        return candidate;
      }
    }
    throw new CustomEndpointInvocationException(
        StandardHttpStatus.INTERNAL_SERVER_ERROR,
        CustomEndpointConstant.ERR_DELEGATE_METHOD_NOT_FOUND,
        "No matching method " + methodName + " with " + paramCount + " params found on " + targetBean.getClass().getSimpleName()
    );
  }

  /**
   * Checks if candidate method matches the given name and parameter count.
   *
   * @param candidate method descriptor to inspect
   * @param expectedName expected method name
   * @param expectedCount expected parameter count
   * @return true if method matches
   */
  public boolean isMethodSignatureMatching(final Method candidate, final String expectedName, final int expectedCount) {
    if (!Objects.equals(candidate.getName(), expectedName)) {
      return false;
    }
    return candidate.getParameterCount() == expectedCount;
  }

  /**
   * Reflectively invokes the target method on the target bean with given arguments.
   *
   * @param targetBean target bean instance
   * @param method target method descriptor
   * @param args method arguments
   * @return raw invocation result
   */
  public Object executeReflectiveInvocation(final Object targetBean, final Method method, final Object[] args) {
    try {
      if (Objects.isNull(args)) {
        return method.invoke(targetBean);
      }
      return method.invoke(targetBean, args);
    } catch (final InvocationTargetException ex) {
      final Throwable cause = ex.getCause();
      if (cause instanceof RuntimeException runtimeException) {
        throw runtimeException;
      }
      throw new CustomEndpointInvocationException(
          StandardHttpStatus.INTERNAL_SERVER_ERROR,
          CustomEndpointConstant.ERR_DELEGATE_INVOCATION_FAILED,
          "Delegate execution failed: " + ex.getMessage()
      );
    } catch (final IllegalAccessException ex) {
      throw new CustomEndpointInvocationException(
          StandardHttpStatus.INTERNAL_SERVER_ERROR,
          CustomEndpointConstant.ERR_DELEGATE_INVOCATION_FAILED,
          "Illegal access executing delegate: " + ex.getMessage()
      );
    }
  }

  /**
   * Packages the raw invocation result into a standard {@link ApiResponse}.
   *
   * @param rawResult raw return value
   * @return normalized ApiResponse
   */
  public Object packageInvocationResult(final Object rawResult) {
    if (rawResult instanceof ApiResponse<?> apiResponse) {
      return apiResponse;
    }
    return ApiResponse.success(rawResult);
  }
}

