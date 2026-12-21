package io.github.natswarchuan.config.resolver;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.ResolverConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.common.util.AnnotationReflectionUtil;
import io.github.natswarchuan.common.util.AutoResolverTargetGuardUtil;
import io.github.natswarchuan.common.util.MethodParameterReflectionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.common.util.ScalarTypeConversionUtil;
import io.github.natswarchuan.core.annotation.AutoVariable;
import io.github.natswarchuan.core.resolver.DynamicMethodArgumentResolver;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

/**
 * Method argument resolver resolving method parameters annotated with {@link AutoVariable}.
 *
 * <p>Extracts URI template path variables (e.g. {@code /api/v1/products/{id}}) and binds them
 * into strongly-typed parameter types such as {@link UUID}, {@link Long}, or {@link String}.
 *
 * <p>Pure Java component declaring zero compile-time Spring WebMVC imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public class AutoVariableMethodArgumentResolver implements DynamicMethodArgumentResolver {

  private final ControllerToApiProperties frameworkProperties;

  /** Default constructor keeping backward compatibility with standalone resolver instantiation. */
  public AutoVariableMethodArgumentResolver() {
    this(null);
  }

  /** DI constructor honoring {@code app.framework.aop.fail-fast-missing-parameters-flag}. */
  public AutoVariableMethodArgumentResolver(final ControllerToApiProperties frameworkProperties) {
    this.frameworkProperties = frameworkProperties;
  }

  /** {@inheritDoc} */
  @Override
  public Object resolveArgument(final Object parameter, final Object webRequest) throws Exception {
    return resolveArgument(parameter, null, webRequest, null);
  }

  /**
   * Checks whether parameter is annotated with @AutoVariable.
   *
   * @param parameter parameter descriptor
   * @return true if supported
   */
  public boolean supportsParameter(final Object parameter) {
    if (Objects.isNull(parameter)) {
      return false;
    }
    final Annotation[] annotations = extractParameterAnnotations(parameter);
    for (final Annotation annotation : annotations) {
      final String simpleName = annotation.annotationType().getSimpleName();
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_AUTO_VARIABLE)) {
        return true;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_FRAMEWORK_VARIABLE)) {
        return true;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_PATH_VARIABLE)) {
        return AutoResolverTargetGuardUtil.isNwvmcManagedControllerParameter(parameter);
      }
    }
    return false;
  }

  /**
   * Resolves path variable from URI template variables attribute.
   *
   * @param parameter method parameter metadata
   * @param mavContainer model container
   * @param webRequest native web request
   * @param binderFactory binder factory
   * @return converted typed path variable value
   */
  public Object resolveArgument(
      final Object parameter,
      final Object mavContainer,
      final Object webRequest,
      final Object binderFactory) {
    final Annotation autoVar = resolveAutoVariableAnnotation(parameter);
    final String varName = resolveVariableName(parameter, autoVar);

    final Map<String, String> uriVariables = extractUriTemplateVariables(webRequest);
    if (Objects.isNull(uriVariables)) {
      return null;
    }

    final String rawValue = uriVariables.get(varName);
    if (Objects.isNull(rawValue)) {
      return null;
    }
    if (rawValue.trim().isEmpty()) {
      return null;
    }

    final Class<?> paramType = extractParameterType(parameter);
    return convertPathValue(rawValue, paramType);
  }

  /**
   * Extracts URI template variables map from web request attribute reflectively.
   *
   * @param webRequest native request
   * @return map of URI variables or null
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public Map<String, String> extractUriTemplateVariables(final Object webRequest) {
    if (Objects.isNull(webRequest)) {
      return null;
    }
    try {
      final Method method = ReflectionMetadataCacheUtil.resolveMethod(
          webRequest.getClass(), CommonConstant.STR_GET_ATTRIBUTE, String.class, int.class);
      if (Objects.isNull(method)) {
        return null;
      }
      return (Map<String, String>) method.invoke(
          webRequest,
          BridgeConstant.ATTR_URI_TEMPLATE_VARIABLES,
          CommonConstant.ZERO
      );
    } catch (final Exception ex) {
      return null;
    }
  }

  /**
   * Finds the AutoVariable or FrameworkVariable annotation on parameter.
   *
   * @param parameter method parameter descriptor
   * @return annotation instance or null
   */
  public Annotation resolveAutoVariableAnnotation(final Object parameter) {
    final Annotation[] annotations = extractParameterAnnotations(parameter);
    for (final Annotation annotation : annotations) {
      final String simpleName = annotation.annotationType().getSimpleName();
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_AUTO_VARIABLE)) {
        return annotation;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_PATH_VARIABLE)) {
        return annotation;
      }
      if (Objects.equals(simpleName, ResolverConstant.ANNOTATION_FRAMEWORK_VARIABLE)) {
        return annotation;
      }
    }
    return null;
  }

  /**
   * Determines variable name from annotation or parameter metadata.
   *
   * @param parameter method parameter
   * @param autoVar annotation instance
   * @return variable identifier string
   */
  public String resolveVariableName(final Object parameter, final Annotation autoVar) {
    if (Objects.isNull(autoVar)) {
      return extractParameterName(parameter);
    }
    final String nameAttr = AnnotationReflectionUtil.getStringAttribute(
        autoVar, CommonConstant.STR_NAME, ResolverConstant.EMPTY_STRING);
    if (!nameAttr.isEmpty()) {
      return nameAttr;
    }
    final String valueAttr = AnnotationReflectionUtil.getStringAttribute(
        autoVar, CommonConstant.STR_VALUE, ResolverConstant.EMPTY_STRING);
    if (!valueAttr.isEmpty()) {
      return valueAttr;
    }
    final String reflected = extractParameterName(parameter);
    AutoResolverTargetGuardUtil.handleMissingParametersFlag(reflected, resolveFailFastParameters());
    return reflected;
  }

  /** Reads optional {@code failFastMissingParametersFlag} from injected framework properties. */
  public boolean resolveFailFastParameters() {
    if (Objects.isNull(this.frameworkProperties)) {
      return false;
    }
    if (Objects.isNull(this.frameworkProperties.getAop())) {
      return false;
    }
    return this.frameworkProperties.getAop().isFailFastMissingParametersFlag();
  }

  /**
   * Converts raw string value to parameter type safely.
   *
   * @param rawValue string value
   * @param targetType target Class
   * @return typed instance
   */
  public Object convertPathValue(final String rawValue, final Class<?> targetType) {
    if (Objects.isNull(rawValue)) {
      return null;
    }
    return ScalarTypeConversionUtil.convertValue(
        rawValue.trim(), targetType, CommonConstant.STR_AUTO_VARIABLE);
  }

  /**
   * Extracts parameter annotations via cached reflection.
   *
   * @param parameter parameter metadata
   * @return array of annotations
   */
  public Annotation[] extractParameterAnnotations(final Object parameter) {
    return MethodParameterReflectionUtil.resolveParameterAnnotations(parameter);
  }

  /**
   * Extracts parameter type class via cached reflection.
   *
   * @param parameter parameter metadata
   * @return parameter type
   */
  public Class<?> extractParameterType(final Object parameter) {
    return Objects.requireNonNullElse(
        MethodParameterReflectionUtil.resolveParameterType(parameter), Object.class);
  }

  /**
   * Extracts parameter name via cached reflection.
   *
   * @param parameter parameter metadata
   * @return parameter name string
   */
  public String extractParameterName(final Object parameter) {
    return Objects.requireNonNullElse(
        MethodParameterReflectionUtil.resolveParameterName(parameter),
        ResolverConstant.EMPTY_STRING);
  }
}
