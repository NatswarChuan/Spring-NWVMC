package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java utility extracting OpenAPI path placeholders and {@link AutoParam} query parameters
 * onto Swagger {@link Operation} descriptors.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class OpenApiParameterSchemaUtil {

  private OpenApiParameterSchemaUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Extracts `{variable}` placeholders from a URI path and adds them as required path parameters.
   *
   * @param operation target OpenAPI Operation
   * @param fullPath endpoint URI path
   */
  public static void appendPathParameters(final Operation operation, final String fullPath) {
    for (final String varName : extractBracedVariables(fullPath)) {
      final Parameter pathParam =
          new Parameter()
              .in(OpenApiConstant.PARAM_IN_PATH)
              .name(varName)
              .required(true)
              .schema(new StringSchema());
      operation.addParametersItem(pathParam);
    }
  }

  /**
   * Parses all `{name}` token names from a URI path string.
   *
   * @param fullPath endpoint URI path
   * @return list of variable names
   */
  public static List<String> extractBracedVariables(final String fullPath) {
    final List<String> vars = new ArrayList<>();
    int openIdx = fullPath.indexOf(OpenApiConstant.PATH_VAR_OPEN_BRACE);
    while (openIdx >= CommonConstant.ZERO) {
      final int closeIdx = fullPath.indexOf(OpenApiConstant.PATH_VAR_CLOSE_BRACE, openIdx);
      if (closeIdx <= openIdx) {
        break;
      }
      vars.add(fullPath.substring(openIdx + CommonConstant.ONE, closeIdx));
      openIdx = fullPath.indexOf(OpenApiConstant.PATH_VAR_OPEN_BRACE, closeIdx);
    }
    return vars;
  }

  /**
   * Inspects method parameters for {@link AutoParam} annotations and adds them as OpenAPI query
   * parameters.
   *
   * @param operation target OpenAPI Operation
   * @param method controller method
   */
  public static void appendQueryParameters(final Operation operation, final Method method) {
    for (final java.lang.reflect.Parameter param : method.getParameters()) {
      final AutoParam autoParam = param.getAnnotation(AutoParam.class);
      if (Objects.nonNull(autoParam)) {
        appendSingleQueryParam(operation, param, autoParam);
      }
    }
  }

  /**
   * Appends a single query parameter from an {@link AutoParam} annotation.
   *
   * @param operation target OpenAPI Operation
   * @param param reflection parameter
   * @param autoParam AutoParam annotation
   */
  public static void appendSingleQueryParam(
      final Operation operation,
      final java.lang.reflect.Parameter param,
      final AutoParam autoParam) {
    if (Map.class.isAssignableFrom(param.getType())) {
      return;
    }
    String paramName = autoParam.name();
    if (paramName.isEmpty()) {
      paramName = autoParam.value();
    }
    if (paramName.isEmpty()) {
      paramName = param.getName();
    }
    final Parameter queryParam =
        new Parameter()
            .in(OpenApiConstant.PARAM_IN_QUERY)
            .name(paramName)
            .required(autoParam.required())
            .schema(new StringSchema());
    OpenApiAnnotationExtractorUtil.applyParameterMetadata(queryParam, param);
    operation.addParametersItem(queryParam);
  }
}

