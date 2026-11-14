package io.github.natswarchuan.config;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.constant.StandardHttpMethod;
import io.github.natswarchuan.core.annotation.AutoParam;
import io.github.natswarchuan.core.bridge.SpringMvcEndpointBridgeHelper;
import io.github.natswarchuan.core.bridge.SpringRuntimeBridge;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure Java OpenAPI 3.0 synthesis utility populating Swagger UI with all dynamically registered
 * {@code @AutoRestController} proxy endpoints, concrete framework endpoints, and JWT Bearer
 * security schemes.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
public final class OpenApiDynamicPathsHelper {

  private OpenApiDynamicPathsHelper() {
    // Utility class - prevent instantiation
  }

  /**
   * Records a dynamically registered controller endpoint into the global OpenAPI path registry.
   *
   * @param proxyInstance controller proxy or concrete controller bean
   * @param fullPath normalized endpoint URI path
   * @param method target controller method
   */
  public static void recordDynamicEndpoint(
      final Object proxyInstance, final String fullPath, final Method method) {
    if (Objects.isNull(proxyInstance)) {
      return;
    }
    if (Objects.isNull(fullPath)) {
      return;
    }
    if (Objects.isNull(method)) {
      return;
    }
    final String tag = resolveControllerTag(proxyInstance, method);
    final List<String> httpMethods = SpringMvcEndpointBridgeHelper.resolveAllHttpMethods(method);
    final PathItem pathItem =
        OpenApiConstant.DYNAMIC_OPENAPI_PATHS.computeIfAbsent(fullPath, k -> new PathItem());
    for (final String verb : httpMethods) {
      final Operation operation = buildOperation(tag, fullPath, method);
      configureOperationForVerb(pathItem, verb, operation);
    }
  }

  /**
   * Resolves a descriptive controller tag name for grouping endpoints in Swagger UI.
   *
   * @param proxyInstance controller instance
   * @param method controller method
   * @return tag name string
   */
  public static String resolveControllerTag(final Object proxyInstance, final Method method) {
    final Class<?> instanceClass = proxyInstance.getClass();
    if (!Proxy.isProxyClass(instanceClass)) {
      return method.getDeclaringClass().getSimpleName();
    }
    final Class<?>[] interfaces = instanceClass.getInterfaces();
    if (interfaces.length == CommonConstant.ZERO) {
      return method.getDeclaringClass().getSimpleName();
    }
    return interfaces[CommonConstant.ZERO].getSimpleName() + OpenApiConstant.TAG_DYNAMIC_SUFFIX;
  }

  /**
   * Builds an OpenAPI {@link Operation} descriptor with path and query parameters.
   *
   * @param tag controller group tag
   * @param fullPath full URI path
   * @param method controller method
   * @return configured Operation instance
   */
  public static Operation buildOperation(
      final String tag, final String fullPath, final Method method) {
    final Operation operation = new Operation();
    operation.setTags(List.of(tag));
    operation.setSummary(
        method.getName()
            + OpenApiConstant.SUMMARY_OPEN_PAREN
            + fullPath
            + OpenApiConstant.SUMMARY_CLOSE_PAREN);
    operation.setOperationId(
        tag.replace(OpenApiConstant.SPACE_TOKEN, OpenApiConstant.UNDERSCORE_TOKEN)
            + OpenApiConstant.UNDERSCORE_TOKEN
            + method.getName()
            + OpenApiConstant.UNDERSCORE_TOKEN
            + Math.abs(fullPath.hashCode()));
    appendPathParameters(operation, fullPath);
    appendQueryParameters(operation, method);
    final ApiResponses responses = new ApiResponses();
    responses.addApiResponse(
        OpenApiConstant.RESPONSE_200_CODE,
        new ApiResponse().description(OpenApiConstant.RESPONSE_200_DESC));
    operation.setResponses(responses);
    return operation;
  }

  /**
   * Attaches the operation to the PathItem under the given HTTP verb and adds a request body when
   * appropriate.
   *
   * @param pathItem target OpenAPI PathItem
   * @param httpVerb HTTP method string
   * @param operation OpenAPI Operation
   */
  public static void configureOperationForVerb(
      final PathItem pathItem, final String httpVerb, final Operation operation) {
    if (Objects.equals(httpVerb, StandardHttpMethod.GET)) {
      pathItem.setGet(operation);
      return;
    }
    if (Objects.equals(httpVerb, StandardHttpMethod.DELETE)) {
      pathItem.setDelete(operation);
      return;
    }
    attachJsonRequestBody(operation);
    if (Objects.equals(httpVerb, StandardHttpMethod.POST)) {
      pathItem.setPost(operation);
      return;
    }
    if (Objects.equals(httpVerb, StandardHttpMethod.PUT)) {
      pathItem.setPut(operation);
      return;
    }
    if (Objects.equals(httpVerb, StandardHttpMethod.PATCH)) {
      pathItem.setPatch(operation);
    }
  }

  /**
   * Attaches a default JSON object request body schema for write operations.
   *
   * @param operation target OpenAPI Operation
   */
  public static void attachJsonRequestBody(final Operation operation) {
    final MediaType mediaType = new MediaType().schema(new ObjectSchema());
    final Content content = new Content().addMediaType(OpenApiConstant.MEDIA_TYPE_JSON, mediaType);
    operation.setRequestBody(new RequestBody().required(false).content(content));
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
            .required(false)
            .schema(new StringSchema());
    operation.addParametersItem(queryParam);
  }

  /**
   * Configures JWT Bearer security and merges all dynamically registered paths into the given
   * {@link OpenAPI} specification.
   *
   * @param openApi target OpenAPI bean
   */
  public static void enrichOpenApiSpecification(final OpenAPI openApi) {
    if (Objects.isNull(openApi)) {
      return;
    }
    if (Objects.isNull(openApi.getInfo())) {
      openApi.setInfo(
          new Info()
              .title(OpenApiConstant.API_TITLE)
              .version(OpenApiConstant.API_VERSION)
              .description(OpenApiConstant.API_DESCRIPTION));
    }
    final SecurityScheme bearerScheme =
        new SecurityScheme()
            .type(SecurityScheme.Type.HTTP)
            .scheme(OpenApiConstant.SECURITY_SCHEME_TYPE_BEARER)
            .bearerFormat(OpenApiConstant.SECURITY_SCHEME_FORMAT_JWT);
    Components components = openApi.getComponents();
    if (Objects.isNull(components)) {
      components = new Components();
      openApi.setComponents(components);
    }
    components.addSecuritySchemes(OpenApiConstant.SECURITY_SCHEME_BEARER, bearerScheme);
    openApi.addSecurityItem(
        new SecurityRequirement().addList(OpenApiConstant.SECURITY_SCHEME_BEARER));

    Paths paths = openApi.getPaths();
    if (Objects.isNull(paths)) {
      paths = new Paths();
      openApi.setPaths(paths);
    }
    for (final Map.Entry<String, PathItem> entry : OpenApiConstant.DYNAMIC_OPENAPI_PATHS.entrySet()) {
      paths.addPathItem(entry.getKey(), entry.getValue());
    }
  }

  /**
   * Synchronizes the active {@link OpenAPI} bean in the host ApplicationContext after all dynamic
   * proxy controllers have been registered.
   *
   * @param applicationContext host ApplicationContext
   */
  public static void synchronizeOpenApiBeanInContext(final Object applicationContext) {
    if (Objects.isNull(applicationContext)) {
      return;
    }
    final OpenAPI openApi = SpringRuntimeBridge.getBean(applicationContext, OpenAPI.class);
    if (Objects.nonNull(openApi)) {
      enrichOpenApiSpecification(openApi);
    }
    try {
      final Map<String, OpenAPI> allBeans =
          SpringRuntimeBridge.createFrameworkContextAdapter(applicationContext)
              .getBeansOfType(OpenAPI.class);
      for (final OpenAPI bean : allBeans.values()) {
        enrichOpenApiSpecification(bean);
      }
    } catch (final Exception ignored) {
      // Safe fallback when context does not support getBeansOfType
    }
  }
}
