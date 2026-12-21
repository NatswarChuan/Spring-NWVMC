package io.github.natswarchuan.config.resolver;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ResolverConstant;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.common.util.AutoResolverTargetGuardUtil;
import io.github.natswarchuan.common.util.MethodParameterReflectionUtil;
import io.github.natswarchuan.common.util.MultipartFileReflectionUtil;
import io.github.natswarchuan.common.util.ScalarTypeConversionUtil;
import io.github.natswarchuan.common.util.WebRequestParameterUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.resolver.DynamicMethodArgumentResolver;
import io.github.natswarchuan.exception.InvalidParameterException;
import java.lang.annotation.Annotation;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/**
 * Method argument resolver resolving method parameters annotated with {@link AutoParam}.
 *
 * <p>Supports extracting multi-value query parameter maps ({@code Map<String, String>}) as well as
 * scalar primitives ({@code int page}, {@code int size}, {@code UUID targetId}).
 *
 * <p>Pure Java component declaring zero compile-time Spring WebMVC imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public class AutoParamMethodArgumentResolver implements DynamicMethodArgumentResolver {

  private final ControllerToApiProperties frameworkProperties;

  /** Standalone no-arg constructor defaulting strict {@code -parameters} fail-fast to false. */
  public AutoParamMethodArgumentResolver() {
    this(null);
  }

  /** Runtime constructor wiring {@code aop.failFastMissingParametersFlag} enforcement. */
  public AutoParamMethodArgumentResolver(final ControllerToApiProperties frameworkProperties) {
    this.frameworkProperties = frameworkProperties;
  }

  /** Resolves whether missing javac {@code -parameters} metadata must fail fast. */
  public boolean isFailFastMissingParametersFlag() {
    if (Objects.isNull(frameworkProperties)) {
      return false;
    }
    if (Objects.isNull(frameworkProperties.getAop())) {
      return false;
    }
    return frameworkProperties.getAop().isFailFastMissingParametersFlag();
  }

  /** {@inheritDoc} */
  @Override
  public Object resolveArgument(final Object parameter, final Object webRequest) throws Exception {
    return resolveArgument(parameter, null, webRequest, null);
  }

  /**
   * Checks if parameter is annotated with @AutoParam.
   *
   * @param parameter parameter metadata descriptor
   * @return true if supported
   */
  public boolean supportsParameter(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return false;
    }
    final Annotation[] annotations = extractParameterAnnotations(parameter);
    for (final Annotation annotation : annotations) {
      final String simpleName = annotation.annotationType().getSimpleName();
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_AUTO_PARAM)) {
        return true;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_FRAMEWORK_PARAM)) {
        return true;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_REQUEST_PARAM)) {
        return AutoResolverTargetGuardUtil.isNwvmcManagedControllerParameter(parameter);
      }
    }
    return false;
  }

  /**
   * Resolves query parameter value from inbound HTTP request.
   *
   * @param parameter method parameter metadata
   * @param mavContainer model container
   * @param webRequest native web request
   * @param binderFactory binder factory
   * @return converted typed parameter value or default
   */
  public Object resolveArgument(
      final Object parameter,
      final Object mavContainer,
      final Object webRequest,
      final Object binderFactory) {
    final Class<?> paramType = extractParameterType(parameter);
    if (Map.class.isAssignableFrom(paramType)) {
      return resolveQueryParameterMap(webRequest);
    }

    final Annotation autoParam = resolveAutoParamAnnotation(parameter);
    final String paramName = resolveParameterName(parameter, autoParam);
    final Object multipartFile = extractMultipartFileIfPresent(webRequest, paramName);
    if (Objects.nonNull(multipartFile)) {
      return multipartFile;
    }
    final String rawValue = extractQueryParameter(webRequest, paramName);
    final Object resolvedRaw = resolveNonBlankScalar(rawValue, paramType);
    if (Objects.nonNull(resolvedRaw)) {
      return resolvedRaw;
    }
    final String defaultValue = resolveDefaultValue(autoParam);
    final Object resolvedDefault = resolveNonBlankScalar(defaultValue, paramType);
    if (Objects.nonNull(resolvedDefault)) {
      return resolvedDefault;
    }
    if (isRequiredAnnotation(autoParam)) {
      throw new InvalidParameterException(
          paramName, CommonConstant.MSG_REQUIRED_PARAM_MISSING + paramName);
    }
    return null;
  }

  /** Evaluates whether the parameter annotation marks this query parameter as mandatory. */
  public boolean isRequiredAnnotation(final Annotation autoParam) {
    if (Objects.isNull(autoParam)) {
      return false;
    }
    return AnnotationReflectionUtil.getBooleanAttribute(
        autoParam, ResolverConstant.ATTR_REQUIRED, true);
  }

  /**
   * Converts a non-null, non-blank raw or default value into target scalar parameter type.
   *
   * @param candidate candidate string value
   * @param paramType target parameter Class
   * @return converted scalar value or {@code null}
   */
  public Object resolveNonBlankScalar(final String candidate, final Class<?> paramType) {
    if (Objects.isNull(candidate)) {
      return null;
    }
    if (candidate.trim().isEmpty()) {
      return null;
    }
    return convertScalarValue(candidate, paramType);
  }

  /**
   * Collects all query parameters from current request into a Map.
   *
   * @param webRequest native web request
   * @return parameter key-value map
   */
  public Map<String, String> resolveQueryParameterMap(final Object webRequest) {
    return WebRequestParameterUtil.resolveQueryParameterMap(webRequest);
  }

  /**
   * Extracts multipart file object from MultipartHttpServletRequest reflectively if present.
   *
   * @param webRequest native web request
   * @param paramName multipart parameter name
   * @return MultipartFile instance or null
   */
  public Object extractMultipartFileIfPresent(final Object webRequest, final String paramName) {
    return MultipartFileReflectionUtil.extractMultipartFile(webRequest, paramName);
  }

  /**
   * Extracts single query parameter value from web request.
   *
   * @param webRequest native request
   * @param paramName parameter name
   * @return parameter value string or null
   */
  public String extractQueryParameter(final Object webRequest, final String paramName) {
    return WebRequestParameterUtil.extractQueryParameter(webRequest, paramName);
  }

  /**
   * Finds the AutoParam or FrameworkParam annotation on the parameter.
   *
   * @param parameter method parameter descriptor
   * @return annotation instance or null
   */
  public Annotation resolveAutoParamAnnotation(final Object parameter) {
    final Annotation[] annotations = extractParameterAnnotations(parameter);
    for (final Annotation annotation : annotations) {
      final String simpleName = annotation.annotationType().getSimpleName();
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_AUTO_PARAM)) {
        return annotation;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_REQUEST_PARAM)) {
        return annotation;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_FRAMEWORK_PARAM)) {
        return annotation;
      }
    }
    return null;
  }

  /**
   * Determines parameter name from annotation or parameter reflection.
   *
   * @param parameter method parameter
   * @param autoParam annotation descriptor
   * @return parameter name string
   */
  public String resolveParameterName(final Object parameter, final Annotation autoParam) {
    if (Objects.isNull(autoParam)) {
      return extractParameterName(parameter);
    }
    final String nameAttr = AnnotationReflectionUtil.getStringAttribute(
        autoParam, CommonConstant.STR_NAME, ResolverConstant.EMPTY_STRING);
    if (!nameAttr.isEmpty()) {
      return nameAttr;
    }
    final String valueAttr = AnnotationReflectionUtil.getStringAttribute(
        autoParam, CommonConstant.STR_VALUE, ResolverConstant.EMPTY_STRING);
    if (!valueAttr.isEmpty()) {
      return valueAttr;
    }
    final String reflected = extractParameterName(parameter);
    AutoResolverTargetGuardUtil.handleMissingParametersFlag(
        reflected, isFailFastMissingParametersFlag());
    return reflected;
  }

  /**
   * Resolves default value declared on annotation.
   *
   * @param autoParam annotation instance
   * @return default value or null
   */
  public String resolveDefaultValue(final Annotation autoParam) {
    if (Objects.isNull(autoParam)) {
      return null;
    }
    final String defaultValue = AnnotationReflectionUtil.getStringAttribute(autoParam, CommonConstant.STR_DEFAULT_VALUE, ResolverConstant.EMPTY_STRING);
    if (defaultValue.isEmpty()) {
      return null;
    }
    if (Objects.equals(defaultValue, CommonConstant.STR_N_T_T_N_T_T_N_U_E000_U_E001_U_E002_N)) {
      return null;
    }
    return defaultValue;
  }

  /** Converts a raw string value into target scalar type. */
  public Object convertScalarValue(final String rawValue, final Class<?> targetType) {
    if (Objects.isNull(rawValue)) {
      return null;
    }
    return ScalarTypeConversionUtil.convertValue(
        rawValue.trim(), targetType, CommonConstant.STR_AUTO_PARAM);
  }

  /** Extracts parameter annotations via cached reflection. */
  public Annotation[] extractParameterAnnotations(final Object parameter) {
    return MethodParameterReflectionUtil.resolveParameterAnnotations(parameter);
  }

  /** Extracts parameter type class via cached reflection. */
  public Class<?> extractParameterType(final Object parameter) {
    return Objects.requireNonNullElse(
        MethodParameterReflectionUtil.resolveParameterType(parameter), Object.class);
  }

  /** Extracts parameter name via cached reflection. */
  public String extractParameterName(final Object parameter) {
    return Objects.requireNonNullElse(
        MethodParameterReflectionUtil.resolveParameterName(parameter),
        ResolverConstant.EMPTY_STRING);
  }
}
