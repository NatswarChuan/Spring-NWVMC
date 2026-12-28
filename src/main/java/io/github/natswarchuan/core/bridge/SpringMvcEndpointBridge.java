package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.PolicyConstant;
import io.github.natswarchuan.common.util.MethodHandleCacheUtil;
import io.github.natswarchuan.common.util.OpenApiDynamicPathsUtil;
import io.github.natswarchuan.common.util.PropertyDescriptorCacheUtil;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.bridge.dto.MvcEndpointBindingDto;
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
    for (final Method method : beanClass.getMethods()) {
      final List<String> httpMethods = resolveAllHttpMethods(method);
      if (!httpMethods.isEmpty()) {
        registerEndpoint(
            MvcEndpointBindingDto.builder()
                .handlerMapping(handlerMapping).proxyInstance(controllerBean)
                .basePath(basePath).method(method).build());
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

  /** Registers a single controller method mapping into RequestMappingHandlerMapping reflectively. */
  public static void registerEndpoint(final MvcEndpointBindingDto binding) {
    if (Objects.isNull(binding.getHandlerMapping())) {
      return;
    }
    if (Objects.isNull(binding.getProxyInstance())) {
      return;
    }
    if (Objects.isNull(binding.getMethod())) {
      return;
    }
    final List<String> httpMethods = resolveAllHttpMethods(binding.getMethod());
    if (httpMethods.isEmpty()) {
      return;
    }
    final String subPath = SpringMvcPathAnnotationBridge.resolveSubPath(binding.getMethod());
    final String fullPath = SpringMvcPathAnnotationBridge.normalizeFullPath(binding.getBasePath(), subPath);
    OpenApiDynamicPathsUtil.recordDynamicEndpoint(binding.getProxyInstance(), fullPath, binding.getMethod());
    for (final String httpMethod : httpMethods) {
      final MvcEndpointBindingDto resolved = binding.toBuilder().subPath(subPath).fullPath(fullPath).httpMethod(httpMethod).build();
      bindMapping(resolved);
      registerAliasPathsIfApplicable(resolved);
    }
  }

  /** Registers alias URI paths for AI, SSE stream, and policy endpoints when applicable. */
  public static void registerAliasPathsIfApplicable(final MvcEndpointBindingDto binding) {
    final String subPath = binding.getSubPath();
    if (Objects.equals(subPath, CommonConstant.STR_AI_QUERY)) {
      bindAlias(binding, CommonConstant.STR_AI_QUERY_2);
    }
    if (Objects.equals(subPath, CommonConstant.STR_AI_QUERY_2)) {
      bindAlias(binding, CommonConstant.STR_AI_QUERY);
    }
    if (Objects.equals(subPath, CommonConstant.STR_AI_CONTEXT)) {
      bindAlias(binding, CommonConstant.STR_AI_CONTEXT_2);
    }
    if (Objects.equals(subPath, CommonConstant.STR_AI_CONTEXT_2)) {
      bindAlias(binding, CommonConstant.STR_AI_CONTEXT);
    }
    if (Objects.equals(subPath, ApiEndpointConstant.PATH_EVENTS_STREAM)) {
      bindAlias(binding, ApiEndpointConstant.PATH_STREAM);
    }
    if (Objects.equals(subPath, ApiEndpointConstant.PATH_STREAM)) {
      bindAlias(binding, ApiEndpointConstant.PATH_EVENTS_STREAM);
    }
    if (Objects.equals(subPath, ApiEndpointConstant.PATH_HUMAN_POLICY)) {
      bindAlias(binding, PolicyConstant.PATH_POLICY_SUMMARY);
    }
    if (Objects.equals(subPath, PolicyConstant.PATH_POLICY_SUMMARY)) {
      bindAlias(binding, ApiEndpointConstant.PATH_HUMAN_POLICY);
    }
  }

  /** Normalizes an alias subpath, records OpenAPI alias metadata, and binds the mapping. */
  public static void bindAlias(final MvcEndpointBindingDto binding, final String aliasSubPath) {
    final String normalized =
        SpringMvcPathAnnotationBridge.normalizeFullPath(binding.getBasePath(), aliasSubPath);
    OpenApiDynamicPathsUtil.recordDynamicEndpoint(
        binding.getProxyInstance(), normalized, binding.getMethod());
    bindMapping(binding.toBuilder().fullPath(normalized).build());
  }

  /** Binds a single endpoint route mapping into RequestMappingHandlerMapping. */
  public static void bindMapping(final MvcEndpointBindingDto binding) {
    final String fullPath = binding.getFullPath();
    final String httpMethod = binding.getHttpMethod();
    final Method method = binding.getMethod();
    try {
      final Object mappingInfo =
          SpringMvcPathAnnotationBridge.createRequestMappingInfo(
              fullPath, httpMethod, binding.getHandlerMapping());
      if (Objects.isNull(mappingInfo)) {
        return;
      }
      final MethodHandle registerHandle = resolveRegisterMappingHandle(binding.getHandlerMapping());
      if (Objects.isNull(registerHandle)) {
        return;
      }
      registerHandle.invoke(binding.getHandlerMapping(), mappingInfo, binding.getProxyInstance(), method);
      log.info(CommonConstant.STR_MAPPED_DYNAMIC_ENDPOINT, httpMethod, fullPath, method.getDeclaringClass().getSimpleName(), method.getName());
    } catch (final Throwable ex) {
      log.debug(CommonConstant.STR_REGISTER_MAPPING_INVOCATION_SKIPPED, httpMethod, fullPath, ex.getMessage(), ex);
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
