package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.StandardHttpMethodConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.annotation.Annotation;
import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge extracting HTTP verbs, mapping annotations, and URI paths from
 * framework and Spring WebMVC controller methods without compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
@Slf4j
public final class SpringMvcPathAnnotationBridge {

  private SpringMvcPathAnnotationBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Maps a single method annotation to its corresponding HTTP verb.
   *
   * @param annotation method annotation
   * @return HTTP verb string or {@code null}
   */
  public static String mapAnnotationToHttpVerb(final Annotation annotation) {
    final String simpleName = annotation.annotationType().getSimpleName();
    if (Objects.equals(simpleName, CommonConstant.STR_GET_MAPPING)) {
      return StandardHttpMethodConstant.GET;
    }
    if (Objects.equals(simpleName, CommonConstant.STR_AUTO_GET)) {
      return StandardHttpMethodConstant.GET;
    }
    if (Objects.equals(simpleName, CommonConstant.STR_POST_MAPPING)) {
      return StandardHttpMethodConstant.POST;
    }
    if (Objects.equals(simpleName, CommonConstant.STR_AUTO_POST)) {
      return StandardHttpMethodConstant.POST;
    }
    if (Objects.equals(simpleName, CommonConstant.STR_PUT_MAPPING)) {
      return StandardHttpMethodConstant.PUT;
    }
    if (Objects.equals(simpleName, CommonConstant.STR_AUTO_PUT)) {
      return StandardHttpMethodConstant.PUT;
    }
    if (Objects.equals(simpleName, CommonConstant.STR_PATCH_MAPPING)) {
      return StandardHttpMethodConstant.PATCH;
    }
    if (Objects.equals(simpleName, CommonConstant.STR_AUTO_PATCH)) {
      return StandardHttpMethodConstant.PATCH;
    }
    if (Objects.equals(simpleName, CommonConstant.STR_DELETE_MAPPING)) {
      return StandardHttpMethodConstant.DELETE;
    }
    if (Objects.equals(simpleName, CommonConstant.STR_AUTO_DELETE)) {
      return StandardHttpMethodConstant.DELETE;
    }
    if (Objects.equals(simpleName, CommonConstant.STR_CUSTOM_ENDPOINT)) {
      return AnnotationReflectionUtil.getStringAttribute(
          annotation, CommonConstant.STR_HTTP_METHOD, StandardHttpMethodConstant.GET);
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
      final String extracted = extractMappingOrCustomPath(annotation, simpleName);
      if (!extracted.isEmpty()) {
        return extracted;
      }
    }
    return CommonConstant.EMPTY_STRING;
  }

  /**
   * Extracts a non-empty path from standard, Auto, or {@code @CustomEndpoint} method annotations.
   *
   * @param annotation annotation instance
   * @param simpleName annotation simple name
   * @return extracted path string or empty string
   */
  public static String extractMappingOrCustomPath(
      final Annotation annotation, final String simpleName) {
    if (isStandardOrAutoMapping(simpleName)) {
      return extractAnnotationPath(annotation);
    }
    if (Objects.equals(simpleName, CommonConstant.STR_CUSTOM_ENDPOINT)) {
      return AnnotationReflectionUtil.getStringAttribute(
          annotation, CommonConstant.STR_PATH, CommonConstant.EMPTY_STRING);
    }
    return CommonConstant.EMPTY_STRING;
  }

  /**
   * Checks whether an annotation simple name represents a standard or Auto HTTP mapping.
   *
   * @param simpleName annotation simple name
   * @return {@code true} if mapping annotation
   */
  public static boolean isStandardOrAutoMapping(final String simpleName) {
    if (Objects.isNull(simpleName)) {
      return false;
    }
    return CommonConstant.STANDARD_AND_AUTO_MAPPING_NAMES.contains(simpleName);
  }

  /**
   * Extracts path value from standard or custom mapping annotations.
   *
   * @param annotation annotation instance
   * @return extracted path string or empty string
   */
  public static String extractAnnotationPath(final Annotation annotation) {
    final String[] paths =
        AnnotationReflectionUtil.getStringArrayAttribute(annotation, CommonConstant.STR_VALUE);
    if (paths.length > CommonConstant.ZERO) {
      return paths[CommonConstant.ZERO];
    }
    final String[] pathAttr =
        AnnotationReflectionUtil.getStringArrayAttribute(annotation, CommonConstant.STR_PATH);
    if (pathAttr.length > CommonConstant.ZERO) {
      return pathAttr[CommonConstant.ZERO];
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
    if (isNullOrEmptyPath(subPath)) {
      return basePath;
    }
    if (isNullOrEmptyPath(basePath)) {
      return ensureLeadingSlash(subPath);
    }
    if (subPath.startsWith(CommonConstant.SLASH_SEPARATOR)) {
      return basePath + subPath;
    }
    return basePath + CommonConstant.SLASH_SEPARATOR + subPath;
  }

  /**
   * Ensures a relative path starts with a leading forward slash.
   *
   * @param path path text
   * @return path prefixed with {@code /} if absent
   */
  public static String ensureLeadingSlash(final String path) {
    if (path.startsWith(CommonConstant.SLASH_SEPARATOR)) {
      return path;
    }
    return CommonConstant.SLASH_SEPARATOR + path;
  }

  /**
   * Checks whether a path string is {@code null} or empty.
   *
   * @param path candidate path
   * @return {@code true} if {@code null} or empty
   */
  public static boolean isNullOrEmptyPath(final String path) {
    if (Objects.isNull(path)) {
      return true;
    }
    return path.isEmpty();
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
      if (Objects.isNull(mappedVerb)) {
        continue;
      }
      if (!methods.contains(mappedVerb)) {
        methods.add(mappedVerb);
      }
    }
    return methods;
  }

  /** Backward-compatible 2-arg {@code RequestMappingInfo} builder without handler mapping options. */
  public static Object createRequestMappingInfo(final String path, final String httpMethod) {
    return createRequestMappingInfo(path, httpMethod, null);
  }

  /** Dynamically constructs a {@code RequestMappingInfo} applying host builder options if present. */
  @SuppressWarnings({CommonConstant.SUPPRESS_UNCHECKED, CommonConstant.SUPPRESS_RAWTYPES})
  public static Object createRequestMappingInfo(
      final String path, final String httpMethod, final Object handlerMapping) {
    try {
      final Class<?> infoClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REQUEST_MAPPING_INFO);
      final Class<?> builderInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REQUEST_MAPPING_INFO_BUILDER);
      final Class<?> requestMethodClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_REQUEST_METHOD);
      final Object requestMethodEnum =
          Enum.valueOf((Class<Enum>) requestMethodClass, httpMethod.toUpperCase(Locale.ROOT));

      final Method pathsMethod =
          ReflectionMetadataCacheUtil.resolveMethod(infoClass, CommonConstant.STR_PATHS, String[].class);
      final Object pathsBuilder = pathsMethod.invoke(null, (Object) new String[] {path});

      final Method methodsMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              builderInterface, CommonConstant.STR_METHODS, requestMethodClass.arrayType());
      final Object arrayInstance = Array.newInstance(requestMethodClass, CommonConstant.ONE);
      Array.set(arrayInstance, CommonConstant.ZERO, requestMethodEnum);

      final Object methodBuilder = methodsMethod.invoke(pathsBuilder, arrayInstance);
      applyHandlerMappingBuilderOptions(methodBuilder, builderInterface, handlerMapping);
      final Method buildMethod =
          ReflectionMetadataCacheUtil.resolveMethod(builderInterface, CommonConstant.STR_BUILD);
      return buildMethod.invoke(methodBuilder);
    } catch (final Exception ex) {
      log.warn(
          CommonConstant.STR_CREATE_REQUEST_MAPPING_INFO_REFLECTI,
          path,
          httpMethod,
          ex.getMessage(),
          ex);
      return null;
    }
  }

  /** Applies {@code handlerMapping.getBuilderConfiguration()} when available for Boot 3.4/3.5+. */
  public static void applyHandlerMappingBuilderOptions(
      final Object methodBuilder, final Class<?> builderInterface, final Object handlerMapping) {
    if (Objects.isNull(handlerMapping)) {
      return;
    }
    try {
      final Method getCfg =
          ReflectionMetadataCacheUtil.resolveMethod(
              handlerMapping.getClass(),
              io.github.natswarchuan.common.constant.BatchCopyConstant.METHOD_GET_BUILDER_CONFIGURATION);
      if (Objects.isNull(getCfg)) {
        return;
      }
      final Object builderConfig = getCfg.invoke(handlerMapping);
      if (Objects.isNull(builderConfig)) {
        return;
      }
      final Method optionsMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              builderInterface,
              io.github.natswarchuan.common.constant.BatchCopyConstant.METHOD_OPTIONS,
              builderConfig.getClass());
      if (Objects.nonNull(optionsMethod)) {
        optionsMethod.invoke(methodBuilder, builderConfig);
      }
    } catch (final Exception ignored) {
      log.debug(CommonConstant.LOG_DEBUG_BUILDER_OPTIONS_SKIPPED, ignored.getMessage());
    }
  }
}
