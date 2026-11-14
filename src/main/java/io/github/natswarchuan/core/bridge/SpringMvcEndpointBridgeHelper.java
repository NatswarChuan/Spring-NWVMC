package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.PolicyConstant;
import io.github.natswarchuan.common.constant.StandardHttpMethod;
import io.github.natswarchuan.common.util.AnnotationReflectionHelper;
import io.github.natswarchuan.config.OpenApiDynamicPathsHelper;
import io.github.natswarchuan.core.annotation.AutoRestController;
import java.lang.annotation.Annotation;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge registering dynamic RESTful endpoints into host RequestMappingHandlerMapping.
 *
 * <p>Contains zero compile-time Spring imports, adapting to Spring 5, 6, and 7 dynamically at runtime.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public final class SpringMvcEndpointBridgeHelper {

  private SpringMvcEndpointBridgeHelper() {
    // Utility bridge class - prevent instantiation
  }

  /**
   * Registers all annotated endpoint methods of a concrete controller bean into RequestMappingHandlerMapping.
   *
   * @param handlerMapping RequestMappingHandlerMapping instance
   * @param controllerBean concrete controller bean instance
   */
  public static void registerConcreteControllerEndpoints(
      final Object handlerMapping,
      final Object controllerBean) {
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
   * Resolves the base URI path declared on a concrete controller's {@link AutoRestController} annotation.
   *
   * @param beanClass concrete controller class
   * @return base path string or empty string
   */
  public static String resolveConcreteControllerBasePath(final Class<?> beanClass) {
    final AutoRestController annotation = beanClass.getAnnotation(AutoRestController.class);
    if (Objects.isNull(annotation)) {
      return CommonConstant.EMPTY_STRING;
    }
    final String path = annotation.path();
    if (Objects.nonNull(path)) {
      if (!path.trim().isEmpty()) {
        return path.trim();
      }
    }
    final String basePath = annotation.basePath();
    if (Objects.nonNull(basePath)) {
      if (!basePath.trim().isEmpty()) {
        return basePath.trim();
      }
    }
    return CommonConstant.EMPTY_STRING;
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

    final String subPath = resolveSubPath(method);
    final String fullPath = normalizeFullPath(basePath, subPath);

    OpenApiDynamicPathsHelper.recordDynamicEndpoint(proxyInstance, fullPath, method);

    for (final String httpMethod : httpMethods) {
      bindMapping(handlerMapping, proxyInstance, fullPath, httpMethod, method);
      registerAliasPathsIfApplicable(handlerMapping, proxyInstance, basePath, subPath, httpMethod, method);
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
    if (Objects.equals(subPath, "/ai/query")) {
      bindMapping(handlerMapping, proxyInstance, normalizeFullPath(basePath, "/ai-query"), httpMethod, method);
    }
    if (Objects.equals(subPath, "/ai-query")) {
      bindMapping(handlerMapping, proxyInstance, normalizeFullPath(basePath, "/ai/query"), httpMethod, method);
    }
    if (Objects.equals(subPath, "/ai/context")) {
      bindMapping(handlerMapping, proxyInstance, normalizeFullPath(basePath, "/ai-context"), httpMethod, method);
    }
    if (Objects.equals(subPath, "/ai-context")) {
      bindMapping(handlerMapping, proxyInstance, normalizeFullPath(basePath, "/ai/context"), httpMethod, method);
    }
    if (Objects.equals(subPath, ApiEndpointConstant.PATH_EVENTS_STREAM)) {
      bindMapping(handlerMapping, proxyInstance, normalizeFullPath(basePath, ApiEndpointConstant.PATH_STREAM), httpMethod, method);
    }
    if (Objects.equals(subPath, ApiEndpointConstant.PATH_STREAM)) {
      bindMapping(handlerMapping, proxyInstance, normalizeFullPath(basePath, ApiEndpointConstant.PATH_EVENTS_STREAM), httpMethod, method);
    }
    if (Objects.equals(subPath, ApiEndpointConstant.PATH_HUMAN_POLICY)) {
      bindMapping(handlerMapping, proxyInstance, normalizeFullPath(basePath, PolicyConstant.PATH_POLICY_SUMMARY), httpMethod, method);
    }
    if (Objects.equals(subPath, PolicyConstant.PATH_POLICY_SUMMARY)) {
      bindMapping(handlerMapping, proxyInstance, normalizeFullPath(basePath, ApiEndpointConstant.PATH_HUMAN_POLICY), httpMethod, method);
    }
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
      final Method registerMethod = findRegisterMappingMethod(handlerMapping.getClass());
      if (Objects.nonNull(registerMethod)) {
        registerMethod.invoke(handlerMapping, mappingInfo, proxyInstance, method);
        log.info(
            "Mapped dynamic endpoint: [{}] {} -> {}.{}()",
            httpMethod,
            fullPath,
            method.getDeclaringClass().getSimpleName(),
            method.getName()
        );
      }
    } catch (final Exception ex) {
      log.debug("registerMapping invocation skipped for {} {}: {}", httpMethod, fullPath, ex.getMessage());
    }
  }

  /**
   * Finds the 3-argument registerMapping method on RequestMappingHandlerMapping.
   *
   * @param handlerMappingClass handler mapping class
   * @return registerMapping Method or null
   */
  public static Method findRegisterMappingMethod(final Class<?> handlerMappingClass) {
    for (final Method m : handlerMappingClass.getMethods()) {
      if (Objects.equals(m.getName(), "registerMapping")) {
        if (m.getParameterCount() == 3) {
          return m;
        }
      }
    }
    return null;
  }

  /**
   * Dynamically constructs a RequestMappingInfo instance using reflection.
   *
   * @param path full URL path
   * @param httpMethod HTTP method verb
   * @return RequestMappingInfo instance
   */
  @SuppressWarnings({"unchecked", "rawtypes"})
  public static Object createRequestMappingInfo(final String path, final String httpMethod) {
    try {
      final Class<?> infoClass = Class.forName(BridgeConstant.CLASS_REQUEST_MAPPING_INFO);
      final Class<?> builderInterface = Class.forName(BridgeConstant.CLASS_REQUEST_MAPPING_INFO_BUILDER);
      final Class<?> requestMethodClass = Class.forName(BridgeConstant.CLASS_REQUEST_METHOD);
      final Object requestMethodEnum = Enum.valueOf((Class<Enum>) requestMethodClass, httpMethod.toUpperCase());

      final Method pathsMethod = infoClass.getMethod("paths", String[].class);
      final Object pathsBuilder = pathsMethod.invoke(null, (Object) new String[]{path});

      final Method methodsMethod = builderInterface.getMethod("methods", requestMethodClass.arrayType());
      final Object arrayInstance = Array.newInstance(requestMethodClass, 1);
      Array.set(arrayInstance, 0, requestMethodEnum);

      final Object methodBuilder = methodsMethod.invoke(pathsBuilder, arrayInstance);
      final Method buildMethod = builderInterface.getMethod("build");
      return buildMethod.invoke(methodBuilder);
    } catch (final Exception ex) {
      log.warn("createRequestMappingInfo reflection failed for path={}, method={}: {}", path, httpMethod, ex.getMessage());
      return null;
    }
  }

  /**
   * Resolves the primary HTTP method verb from method annotations without compile-time imports.
   *
   * @param method method descriptor
   * @return HTTP method string (GET, POST, PUT, PATCH, DELETE) or null
   */
  public static String resolveHttpMethod(final Method method) {
    final List<String> all = resolveAllHttpMethods(method);
    if (all.isEmpty()) {
      return null;
    }
    return all.get(0);
  }

  /**
   * Resolves all HTTP method verbs declared on a method's annotations.
   *
   * @param method method descriptor
   * @return list of HTTP method strings
   */
  public static List<String> resolveAllHttpMethods(final Method method) {
    final List<String> methods = new ArrayList<>();
    for (final Annotation annotation : method.getAnnotations()) {
      final String mappedVerb = mapAnnotationToHttpVerb(annotation);
      if (Objects.nonNull(mappedVerb)) {
        if (!methods.contains(mappedVerb)) {
          methods.add(mappedVerb);
        }
      }
    }
    return methods;
  }

  /**
   * Maps a single method annotation to its corresponding HTTP verb.
   *
   * @param annotation method annotation
   * @return HTTP verb string or null
   */
  public static String mapAnnotationToHttpVerb(final Annotation annotation) {
    final String simpleName = annotation.annotationType().getSimpleName();
    if (Objects.equals(simpleName, "GetMapping")) {
      return StandardHttpMethod.GET;
    }
    if (Objects.equals(simpleName, "AutoGet")) {
      return StandardHttpMethod.GET;
    }
    if (Objects.equals(simpleName, "PostMapping")) {
      return StandardHttpMethod.POST;
    }
    if (Objects.equals(simpleName, "AutoPost")) {
      return StandardHttpMethod.POST;
    }
    if (Objects.equals(simpleName, "PutMapping")) {
      return StandardHttpMethod.PUT;
    }
    if (Objects.equals(simpleName, "AutoPut")) {
      return StandardHttpMethod.PUT;
    }
    if (Objects.equals(simpleName, "PatchMapping")) {
      return StandardHttpMethod.PATCH;
    }
    if (Objects.equals(simpleName, "AutoPatch")) {
      return StandardHttpMethod.PATCH;
    }
    if (Objects.equals(simpleName, "DeleteMapping")) {
      return StandardHttpMethod.DELETE;
    }
    if (Objects.equals(simpleName, "AutoDelete")) {
      return StandardHttpMethod.DELETE;
    }
    if (Objects.equals(simpleName, "CustomEndpoint")) {
      return AnnotationReflectionHelper.getStringAttribute(
          annotation, "httpMethod", StandardHttpMethod.GET);
    }
    return null;
  }

  /**
   * Resolves subpath from method annotations without compile-time imports.
   *
   * @param method method descriptor
   * @return subpath string or empty string
   */
  public static String resolveSubPath(final Method method) {
    for (final Annotation annotation : method.getAnnotations()) {
      final String simpleName = annotation.annotationType().getSimpleName();
      if (isStandardOrAutoMapping(simpleName)) {
        final String path = extractAnnotationPath(annotation);
        if (!path.isEmpty()) {
          return path;
        }
      }
      if (Objects.equals(simpleName, "CustomEndpoint")) {
        return AnnotationReflectionHelper.getStringAttribute(
            annotation, "path", CommonConstant.EMPTY_STRING);
      }
    }
    return CommonConstant.EMPTY_STRING;
  }

  /**
   * Checks whether an annotation simple name represents a standard or Auto HTTP mapping.
   *
   * @param simpleName annotation simple name
   * @return true if mapping annotation
   */
  public static boolean isStandardOrAutoMapping(final String simpleName) {
    if (simpleName.endsWith("Mapping")) {
      return true;
    }
    return simpleName.startsWith("Auto");
  }

  /**
   * Helper extracting path value from standard or custom mapping annotations.
   *
   * @param annotation annotation instance
   * @return extracted path string or empty
   */
  public static String extractAnnotationPath(final Annotation annotation) {
    final String[] paths = AnnotationReflectionHelper.getStringArrayAttribute(annotation, "value");
    if (paths.length > 0) {
      return paths[0];
    }
    final String[] pathAttr = AnnotationReflectionHelper.getStringArrayAttribute(annotation, "path");
    if (pathAttr.length > 0) {
      return pathAttr[0];
    }
    return CommonConstant.EMPTY_STRING;
  }

  /**
   * Normalizes full URL path by joining base path and subpath.
   *
   * @param basePath base path
   * @param subPath sub path
   * @return normalized full URL path
   */
  public static String normalizeFullPath(final String basePath, final String subPath) {
    if (Objects.isNull(subPath)) {
      return basePath;
    }
    if (subPath.isEmpty()) {
      return basePath;
    }
    if (isNullOrEmptyPath(basePath)) {
      if (subPath.startsWith("/")) {
        return subPath;
      }
      return "/" + subPath;
    }
    if (subPath.startsWith("/")) {
      return basePath + subPath;
    }
    return basePath + "/" + subPath;
  }

  /**
   * Checks whether a path string is null or empty.
   *
   * @param path candidate path
   * @return true if null or empty
   */
  public static boolean isNullOrEmptyPath(final String path) {
    if (Objects.isNull(path)) {
      return true;
    }
    return path.isEmpty();
  }
}
