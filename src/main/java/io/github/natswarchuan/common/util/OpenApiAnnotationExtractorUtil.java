package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Objects;

/**
 * Pure Java utility extracting Swagger/OpenAPI 3.0 metadata annotations ({@link Hidden}, {@link
 * Tag}, {@link Operation}, {@link ApiResponse}, {@link io.swagger.v3.oas.annotations.Parameter},
 * and {@link Schema}) for dynamically registered framework endpoints.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-14
 */
public final class OpenApiAnnotationExtractorUtil {

  private OpenApiAnnotationExtractorUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Determines whether a controller or method is explicitly hidden from OpenAPI documentation via
   * {@link Hidden} or {@code @Operation(hidden = true)}.
   *
   * @param proxyInstance controller bean or proxy instance
   * @param method target controller method
   * @return {@code true} if the endpoint should be omitted from Swagger UI
   */
  public static boolean isEndpointHidden(final Object proxyInstance, final Method method) {
    if (method.isAnnotationPresent(Hidden.class)) {
      return true;
    }
    if (method.getDeclaringClass().isAnnotationPresent(Hidden.class)) {
      return true;
    }
    if (isOperationHidden(method)) {
      return true;
    }
    return isProxyClassOrInterfaceHidden(proxyInstance);
  }

  /**
   * Checks whether {@link Operation} marks an endpoint as hidden.
   *
   * @param method controller method
   * @return {@code true} when {@code @Operation(hidden = true)} is present
   */
  public static boolean isOperationHidden(final Method method) {
    final Operation operation = method.getAnnotation(Operation.class);
    if (Objects.isNull(operation)) {
      return false;
    }
    return operation.hidden();
  }

  /**
   * Checks whether a controller instance class or its dynamic proxy interfaces carry {@link
   * Hidden}.
   *
   * @param proxyInstance controller bean or proxy
   * @return {@code true} if hidden at type level
   */
  public static boolean isProxyClassOrInterfaceHidden(final Object proxyInstance) {
    final Class<?> instanceClass = proxyInstance.getClass();
    if (instanceClass.isAnnotationPresent(Hidden.class)) {
      return true;
    }
    if (!Proxy.isProxyClass(instanceClass)) {
      return false;
    }
    for (final Class<?> iface : instanceClass.getInterfaces()) {
      if (iface.isAnnotationPresent(Hidden.class)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Resolves the OpenAPI group tag from explicit {@link Tag} annotations, falling back to
   * descriptive controller class or dynamic proxy interface naming.
   *
   * @param proxyInstance controller instance
   * @param method controller method
   * @return resolved OpenAPI tag string
   */
  public static String resolveControllerTag(final Object proxyInstance, final Method method) {
    final Tag methodTag = method.getAnnotation(Tag.class);
    if (isNonBlankTag(methodTag)) {
      return methodTag.name().trim();
    }
    final Tag declaringTag = method.getDeclaringClass().getAnnotation(Tag.class);
    if (isNonBlankTag(declaringTag)) {
      return declaringTag.name().trim();
    }
    final Class<?> instanceClass = proxyInstance.getClass();
    if (!Proxy.isProxyClass(instanceClass)) {
      return method.getDeclaringClass().getSimpleName();
    }
    return resolveProxyInterfaceTag(instanceClass, method);
  }

  /**
   * Resolves tag name from dynamic proxy primary interface, honoring {@link Tag} if annotated.
   *
   * @param instanceClass dynamic proxy class
   * @param method invoked method
   * @return resolved interface tag string
   */
  public static String resolveProxyInterfaceTag(
      final Class<?> instanceClass, final Method method) {
    final Class<?>[] interfaces = instanceClass.getInterfaces();
    if (interfaces.length == CommonConstant.ZERO) {
      return method.getDeclaringClass().getSimpleName();
    }
    final Class<?> primaryInterface = interfaces[CommonConstant.ZERO];
    final Tag interfaceTag = primaryInterface.getAnnotation(Tag.class);
    if (isNonBlankTag(interfaceTag)) {
      return interfaceTag.name().trim();
    }
    return primaryInterface.getSimpleName() + OpenApiConstant.TAG_DYNAMIC_SUFFIX;
  }

  /**
   * Checks whether a {@link Tag} annotation defines a non-blank name.
   *
   * @param tag tag annotation instance
   * @return {@code true} when tag has non-blank name
   */
  public static boolean isNonBlankTag(final Tag tag) {
    if (Objects.isNull(tag)) {
      return false;
    }
    return !tag.name().trim().isEmpty();
  }

  /**
   * Applies {@link Operation} summary, description, operationId, tags, and deprecated metadata onto
   * the synthesized OpenAPI operation.
   *
   * @param openApiOp synthesized OpenAPI operation
   * @param method target controller method
   * @param fullPath normalized endpoint URI path
   */
  public static void applyOperationAnnotation(
      final io.swagger.v3.oas.models.Operation openApiOp,
      final Method method,
      final String fullPath) {
    final Operation ann = method.getAnnotation(Operation.class);
    if (Objects.isNull(ann)) {
      return;
    }
    if (!ann.summary().isBlank()) {
      openApiOp.setSummary(ann.summary());
    }
    if (!ann.description().isBlank()) {
      openApiOp.setDescription(ann.description());
    }
    if (!ann.operationId().isBlank()) {
      openApiOp.setOperationId(ann.operationId());
    }
    if (ann.deprecated()) {
      openApiOp.setDeprecated(Boolean.TRUE);
    }
    if (ann.tags().length > CommonConstant.ZERO) {
      openApiOp.setTags(List.of(ann.tags()));
    }
    if (Objects.isNull(openApiOp.getSummary())) {
      openApiOp.setSummary(
          method.getName()
              + OpenApiConstant.SUMMARY_OPEN_PAREN
              + fullPath
              + OpenApiConstant.SUMMARY_CLOSE_PAREN);
    }
  }

  /**
   * Extracts declared {@link ApiResponse} definitions from the method into {@link ApiResponses},
   * preserving real HTTP status documentation or supplying a standard HTTP 200 entry.
   *
   * @param method target controller method
   * @return populated OpenAPI {@link ApiResponses} container
   */
  public static ApiResponses extractApiResponses(final Method method) {
    final ApiResponses responses = new ApiResponses();
    final ApiResponse[] declared = method.getAnnotationsByType(ApiResponse.class);
    for (final ApiResponse item : declared) {
      final String code = resolveResponseCode(item);
      final String desc = resolveResponseDescription(item);
      responses.addApiResponse(
          code, new io.swagger.v3.oas.models.responses.ApiResponse().description(desc));
    }
    if (responses.isEmpty()) {
      responses.addApiResponse(
          OpenApiConstant.RESPONSE_200_CODE,
          new io.swagger.v3.oas.models.responses.ApiResponse()
              .description(OpenApiConstant.RESPONSE_200_DESC));
    }
    return responses;
  }

  /**
   * Resolves HTTP status code string from an {@link ApiResponse} annotation.
   *
   * @param item ApiResponse annotation
   * @return status code string
   */
  public static String resolveResponseCode(final ApiResponse item) {
    if (item.responseCode().isBlank()) {
      return OpenApiConstant.RESPONSE_200_CODE;
    }
    return item.responseCode();
  }

  /**
   * Resolves description text from an {@link ApiResponse} annotation.
   *
   * @param item ApiResponse annotation
   * @return response description string
   */
  public static String resolveResponseDescription(final ApiResponse item) {
    if (item.description().isBlank()) {
      return OpenApiConstant.RESPONSE_200_DESC;
    }
    return item.description();
  }

  /**
   * Enriches an OpenAPI query or path {@link Parameter} with {@link
   * io.swagger.v3.oas.annotations.Parameter} and {@link Schema} documentation metadata.
   *
   * @param openApiParam target OpenAPI Parameter model
   * @param reflectionParam source Java reflection parameter
   */
  public static void applyParameterMetadata(
      final Parameter openApiParam, final java.lang.reflect.Parameter reflectionParam) {
    applyParameterAnnotationMetadata(openApiParam, reflectionParam);
    applyParameterSchemaMetadata(openApiParam, reflectionParam);
  }

  /**
   * Applies {@link io.swagger.v3.oas.annotations.Parameter} metadata onto an OpenAPI parameter.
   *
   * @param openApiParam target OpenAPI Parameter model
   * @param reflectionParam source Java reflection parameter
   */
  public static void applyParameterAnnotationMetadata(
      final Parameter openApiParam, final java.lang.reflect.Parameter reflectionParam) {
    final io.swagger.v3.oas.annotations.Parameter paramAnn =
        reflectionParam.getAnnotation(io.swagger.v3.oas.annotations.Parameter.class);
    if (Objects.isNull(paramAnn)) {
      return;
    }
    if (!paramAnn.description().isBlank()) {
      openApiParam.setDescription(paramAnn.description());
    }
    if (!paramAnn.example().isBlank()) {
      openApiParam.setExample(paramAnn.example());
    }
    if (paramAnn.required()) {
      openApiParam.setRequired(Boolean.TRUE);
    }
  }

  /**
   * Applies {@link Schema} description and example attributes onto an OpenAPI parameter schema.
   *
   * @param openApiParam target OpenAPI Parameter model
   * @param reflectionParam source Java reflection parameter
   */
  public static void applyParameterSchemaMetadata(
      final Parameter openApiParam, final java.lang.reflect.Parameter reflectionParam) {
    final Schema schemaAnn = reflectionParam.getAnnotation(Schema.class);
    if (Objects.isNull(schemaAnn)) {
      return;
    }
    if (Objects.isNull(openApiParam.getSchema())) {
      openApiParam.setSchema(new StringSchema());
    }
    if (!schemaAnn.description().isBlank()) {
      openApiParam.getSchema().setDescription(schemaAnn.description());
    }
    if (!schemaAnn.example().isBlank()) {
      openApiParam.getSchema().setExample(schemaAnn.example());
    }
  }
}

