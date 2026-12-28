package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.CustomEndpointConstant;
import io.github.natswarchuan.common.constant.StandardHttpStatus;
import io.github.natswarchuan.common.response.ApiResponse;
import io.github.natswarchuan.common.util.DynamicResponseUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.annotation.CustomEndpoint;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.exception.CustomEndpointInvocationException;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Helper component executing declarative custom endpoint invocations dynamically.
 *
 * <p>Resolves the target Spring bean, locates the matching method, invokes it with
 * the supplied arguments, and normalizes the return value into a {@code ResponseEntity}.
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
          CommonConstant.STR_MISSING_CUSTOM_ENDPOINT_ANNOTATION
      );
    }

    final Object targetBean = resolveDelegateBean(annotation.delegateBean());
    final String targetMethodName = resolveTargetMethodName(method, annotation);
    final Method targetMethod = findMatchingMethod(targetBean, targetMethodName, method);

    log.info(
        CustomEndpointConstant.LOG_START_CUSTOM_ENDPOINT,
        annotation.path(),
        annotation.httpMethod(),
        annotation.delegateBean(),
        targetMethodName
    );

    final Object rawResult = executeReflectiveInvocation(targetBean, targetMethod, args);
    log.info(CustomEndpointConstant.LOG_FINISH_CUSTOM_ENDPOINT, annotation.path(), targetMethodName);
    return DynamicResponseUtil.packageResponse(method, rawResult);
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
          CommonConstant.STR_DELEGATE_BEAN_NAME_CANNOT_BE_NULL
      );
    }
    final String trimmedName = beanName.trim();
    if (trimmedName.isEmpty()) {
      throw new CustomEndpointInvocationException(
          StandardHttpStatus.INTERNAL_SERVER_ERROR,
          CustomEndpointConstant.ERR_DELEGATE_BEAN_NOT_FOUND,
          CommonConstant.STR_DELEGATE_BEAN_NAME_IS_EMPTY
      );
    }
    if (Objects.isNull(frameworkContext)) {
      throw new CustomEndpointInvocationException(
          StandardHttpStatus.INTERNAL_SERVER_ERROR,
          CustomEndpointConstant.ERR_DELEGATE_BEAN_NOT_FOUND,
          CommonConstant.STR_TARGET_DELEGATE_BEAN_NOT_FOUND_IN_AP + trimmedName
      );
    }
    if (!frameworkContext.containsBean(trimmedName)) {
      throw new CustomEndpointInvocationException(
          StandardHttpStatus.INTERNAL_SERVER_ERROR,
          CustomEndpointConstant.ERR_DELEGATE_BEAN_NOT_FOUND,
          CommonConstant.STR_TARGET_DELEGATE_BEAN_NOT_FOUND_IN_AP + trimmedName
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
   * Locates a matching public method preferring exact parameter types before falling back to
   * parameter arity matching.
   *
   * @param targetBean target Spring bean instance
   * @param methodName target method name
   * @param controllerMethod declared controller interface method descriptor
   * @return matching method descriptor
   */
  public Method findMatchingMethod(
      final Object targetBean, final String methodName, final Method controllerMethod) {
    Objects.requireNonNull(targetBean);
    final Method exactMethod =
        ReflectionMetadataCacheUtil.resolveMethod(
            targetBean.getClass(), methodName, controllerMethod.getParameterTypes());
    if (Objects.nonNull(exactMethod)) {
      return exactMethod;
    }
    return findMatchingMethod(targetBean, methodName, controllerMethod.getParameterCount());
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
        CommonConstant.STR_NO_MATCHING_METHOD + methodName + CommonConstant.STR_WITH + paramCount + CommonConstant.STR_PARAMS_FOUND_ON + targetBean.getClass().getSimpleName()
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
    final java.lang.invoke.MethodHandle handle =
        io.github.natswarchuan.common.util.MethodHandleCacheUtil.resolveMethodHandle(
            targetBean.getClass(), method.getName(), method.getParameterTypes());
    if (Objects.isNull(handle)) {
      throw new CustomEndpointInvocationException(
          StandardHttpStatus.INTERNAL_SERVER_ERROR,
          CustomEndpointConstant.ERR_DELEGATE_INVOCATION_FAILED,
          CommonConstant.STR_ILLEGAL_ACCESS_EXECUTING_DELEGATE + method.getName()
      );
    }
    try {
      if (Objects.isNull(args)) {
        return handle.invoke(targetBean);
      }
      if (args.length == CommonConstant.ZERO) {
        return handle.invoke(targetBean);
      }
      return handle.asSpreader(Object[].class, args.length).invoke(targetBean, args);
    } catch (final RuntimeException ex) {
      throw ex;
    } catch (final Error err) {
      throw err;
    } catch (final Throwable ex) {
      final CustomEndpointInvocationException wrapped =
          new CustomEndpointInvocationException(
              StandardHttpStatus.INTERNAL_SERVER_ERROR,
              CustomEndpointConstant.ERR_DELEGATE_INVOCATION_FAILED,
              CommonConstant.STR_DELEGATE_EXECUTION_FAILED + ex.getMessage()
          );
      wrapped.initCause(ex);
      throw wrapped;
    }
  }

  /**
   * Packages the raw invocation result into a standard {@link ApiResponse}.
   *
   * @param rawResult raw return value
   * @return normalized ApiResponse
   */
  public Object packageInvocationResult(final Object rawResult) {
    if (DynamicResponseUtil.isResponseEntityInstance(rawResult)) {
      return rawResult;
    }
    if (rawResult instanceof ApiResponse<?> apiResponse) {
      return apiResponse;
    }
    return ApiResponse.success(rawResult);
  }
}

