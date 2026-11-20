package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.PolicyConstant;
import io.github.natswarchuan.common.util.MethodHandleCacheUtil;
import io.github.natswarchuan.common.util.OpenApiDynamicPathsUtil;
import io.github.natswarchuan.common.util.PropertyDescriptorCacheUtil;
import io.github.natswarchuan.core.annotation.AutoRestController;
import java.lang.invoke.MethodHandle;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge registering dynamic RESTful endpoints into host
 * RequestMappingHandlerMapping using cached reflection metadata.
 *
 * <p>Contains zero compile-time Spring imports, adapting to Spring 5, 6, and 7 dynamically at runtime.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public final class SpringMvcEndpointBridge {

  private SpringMvcEndpointBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Registers all annotated endpoint methods of a concrete controller bean into
   * RequestMappingHandlerMapping.
   *
   * @param handlerMapping RequestMappingHandlerMapping instance
   * @param controllerBean concrete controller bean instance
   */
  public static void registerConcreteControllerEndpoints(
      final Object handlerMapping, final Object controllerBean) {
    if (Objects.isNull(handlerMapping)) {
      return;
    }
    if (Objects.isNull(controllerBean)) {
      return;
    }
    final Class<?> beanClass = controllerBean.getClass();
    final String basePath = resolveConcreteControllerBasePath(beanClass);
    for (final Method method : beanClass.getDeclaredMethods()) {
      final List<String> httpMethods = resolveAllHttpMethods(method);
      if (!httpMethods.isEmpty()) {
        registerEndpoint(handlerMapping, controllerBean, basePath, method);
      }
    }
  }

  /**
   * Resolves the base URI path declared on a concrete controller's {@link AutoRestController}
   * annotation.
   *
   * @param beanClass concrete controller class
   * @return base path string or empty string
   */
  public static String resolveConcreteControllerBasePath(final Class<?> beanClass) {
    final AutoRestController annotation = beanClass.getAnnotation(AutoRestController.class);
    if (Objects.isNull(annotation)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String trimmedPath = trimIfNonBlank(annotation.path());
    if (!trimmedPath.isEmpty()) {
      return trimmedPath;
    }
    return trimIfNonBlank(annotation.basePath());
  }

  /**
   * Returns trimmed text if non-null and non-blank, otherwise empty string.
   *
   * @param candidate raw text value
   * @return trimmed string or empty string
   */
  public static String trimIfNonBlank(final String candidate) {
    if (Objects.isNull(candidate)) {
      return CommonConstant.EMPTY_STRING;
    }
    return candidate.trim();
  }

  /**
   * Registers a single controller method mapping into RequestMappingHandlerMapping reflectively.
   *
   * @param handlerMapping RequestMappingHandlerMapping instance
   * @param proxyInstance target proxy or controller instance
   * @param basePath base controller URL path
   * @param method controller method
   */
  public static void registerEndpoint(
      final Object handlerMapping,
      final Object proxyInstance,
      final String basePath,
      final Method method) {
    if (Objects.isNull(handlerMapping)) {
      return;
    }
    if (Objects.isNull(proxyInstance)) {
      return;
    }
    if (Objects.isNull(method)) {
      return;
    }
    final List<String> httpMethods = resolveAllHttpMethods(method);
    if (httpMethods.isEmpty()) {
      return;
    }
    final String subPath = SpringMvcPathAnnotationBridge.resolveSubPath(method);
    final String fullPath = SpringMvcPathAnnotationBridge.normalizeFullPath(basePath, subPath);
    OpenApiDynamicPathsUtil.recordDynamicEndpoint(proxyInstance, fullPath, method);
    for (final String httpMethod : httpMethods) {
      bindMapping(handlerMapping, proxyInstance, fullPath, httpMethod, method);
      registerAliasPathsIfApplicable(
          handlerMapping, proxyInstance, basePath, subPath, httpMethod, method);
    }
  }

  /**
   * Registers alias URI paths for AI, SSE stream, and policy endpoints when applicable.
   *
   * @param handlerMapping RequestMappingHandlerMapping instance
   * @param proxyInstance controller instance
   * @param basePath base URL path
   * @param subPath method sub-path
   * @param httpMethod HTTP method verb
   * @param method target method
   */
  public static void registerAliasPathsIfApplicable(
      final Object handlerMapping,
      final Object proxyInstance,
      final String basePath,
      final String subPath,
      final String httpMethod,
      final Method method) {
    if (Objects.equals(subPath, CommonConstant.STR_AI_QUERY)) {
      bindAlias(handlerMapping, proxyInstance, basePath, CommonConstant.STR_AI_QUERY_2, httpMethod, method);
    }
    if (Objects.equals(subPath, CommonConstant.STR_AI_QUERY_2)) {
      bindAlias(handlerMapping, proxyInstance, basePath, CommonConstant.STR_AI_QUERY, httpMethod, method);
    }
    if (Objects.equals(subPath, CommonConstant.STR_AI_CONTEXT)) {
      bindAlias(handlerMapping, proxyInstance, basePath, CommonConstant.STR_AI_CONTEXT_2, httpMethod, method);
    }
    if (Objects.equals(subPath, CommonConstant.STR_AI_CONTEXT_2)) {
      bindAlias(handlerMapping, proxyInstance, basePath, CommonConstant.STR_AI_CONTEXT, httpMethod, method);
    }
    if (Objects.equals(subPath, ApiEndpointConstant.PATH_EVENTS_STREAM)) {
      bindAlias(handlerMapping, proxyInstance, basePath, ApiEndpointConstant.PATH_STREAM, httpMethod, method);
    }
    if (Objects.equals(subPath, ApiEndpointConstant.PATH_STREAM)) {
      bindAlias(handlerMapping, proxyInstance, basePath, ApiEndpointConstant.PATH_EVENTS_STREAM, httpMethod, method);
    }
    if (Objects.equals(subPath, ApiEndpointConstant.PATH_HUMAN_POLICY)) {
      bindAlias(handlerMapping, proxyInstance, basePath, PolicyConstant.PATH_POLICY_SUMMARY, httpMethod, method);
    }
    if (Objects.equals(subPath, PolicyConstant.PATH_POLICY_SUMMARY)) {
      bindAlias(handlerMapping, proxyInstance, basePath, ApiEndpointConstant.PATH_HUMAN_POLICY, httpMethod, method);
    }
  }

  /**
   * Normalizes an alias subpath and binds the endpoint mapping.
   *
   * @param handlerMapping handler mapping instance
   * @param proxyInstance controller proxy
   * @param basePath base path
   * @param aliasSubPath alias subpath
   * @param httpMethod HTTP verb
   * @param method target method
   */
  public static void bindAlias(
      final Object handlerMapping,
      final Object proxyInstance,
      final String basePath,
      final String aliasSubPath,
      final String httpMethod,
      final Method method) {
    final String normalized = SpringMvcPathAnnotationBridge.normalizeFullPath(basePath, aliasSubPath);
    bindMapping(handlerMapping, proxyInstance, normalized, httpMethod, method);
  }

  /**
   * Binds a single endpoint route mapping into RequestMappingHandlerMapping.
   *
   * @param handlerMapping RequestMappingHandlerMapping instance
   * @param proxyInstance target proxy instance
   * @param fullPath target URL path
   * @param httpMethod HTTP method verb
   * @param method controller method
   */
  public static void bindMapping(
      final Object handlerMapping,
      final Object proxyInstance,
      final String fullPath,
      final String httpMethod,
      final Method method) {
    try {
      final Object mappingInfo = createRequestMappingInfo(fullPath, httpMethod);
      if (Objects.isNull(mappingInfo)) {
        return;
      }
      final MethodHandle registerHandle = resolveRegisterMappingHandle(handlerMapping);
      if (Objects.isNull(registerHandle)) {
        return;
      }
      registerHandle.invoke(handlerMapping, mappingInfo, proxyInstance, method);
      log.info(
          CommonConstant.STR_MAPPED_DYNAMIC_ENDPOINT,
          httpMethod,
          fullPath,
          method.getDeclaringClass().getSimpleName(),
          method.getName());
    } catch (final Throwable ex) {
      log.debug(
          CommonConstant.STR_REGISTER_MAPPING_INVOCATION_SKIPPED,
          httpMethod,
          fullPath,
          ex.getMessage(),
          ex);
    }
  }

  /**
   * Resolves cached {@link MethodHandle} for {@code registerMapping}.
   *
   * @param handlerMapping host RequestMappingHandlerMapping
   * @return cached handle or {@code null}
   */
  public static MethodHandle resolveRegisterMappingHandle(final Object handlerMapping) {
    final Method m = findRegisterMappingMethod(handlerMapping.getClass());
    if (Objects.isNull(m)) {
      return null;
    }
    final String key = PropertyDescriptorCacheUtil.buildSignatureKey(
        handlerMapping.getClass(), m.getName(), m.getParameterTypes());
    return MethodHandleCacheUtil.unreflectMethodAndCache(m, key);
  }

  /**
   * Finds the 3-argument registerMapping method on RequestMappingHandlerMapping.
   *
   * @param handlerMappingClass handler mapping class
   * @return registerMapping Method or {@code null}
   */
  public static Method findRegisterMappingMethod(final Class<?> handlerMappingClass) {
    for (final Method method : handlerMappingClass.getMethods()) {
      if (!Objects.equals(method.getName(), CommonConstant.STR_REGISTER_MAPPING)) {
        continue;
      }
      if (method.getParameterCount() == CommonConstant.THREE) {
        return method;
      }
    }
    return null;
  }

  /**
   * Dynamically constructs a RequestMappingInfo instance using cached reflection lookups.
   *
   * @param path full URL path
   * @param httpMethod HTTP method verb
   * @return RequestMappingInfo instance or {@code null}
   */
  public static Object createRequestMappingInfo(final String path, final String httpMethod) {
    return SpringMvcPathAnnotationBridge.createRequestMappingInfo(path, httpMethod);
  }

  /**
   * Resolves the primary HTTP method verb from method annotations without compile-time imports.
   *
   * @param method method descriptor
   * @return HTTP method string (GET, POST, PUT, PATCH, DELETE) or {@code null}
   */
  public static String resolveHttpMethod(final Method method) {
    final List<String> all = resolveAllHttpMethods(method);
    if (all.isEmpty()) {
      return null;
    }
    return all.get(CommonConstant.ZERO);
  }

  /**
   * Resolves all HTTP method verbs declared on a method's annotations.
   *
   * @param method method descriptor
   * @return list of HTTP method strings
   */
  public static List<String> resolveAllHttpMethods(final Method method) {
    return SpringMvcPathAnnotationBridge.resolveAllHttpMethods(method);
  }
}
