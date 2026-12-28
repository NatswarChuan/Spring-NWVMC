package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.OpenApiConstant;
import io.github.natswarchuan.common.constant.StandardHttpMethodConstant;
import io.github.natswarchuan.common.dto.OpenApiOperationRequestDto;
import io.github.natswarchuan.core.bridge.SpringMvcEndpointBridge;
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
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java OpenAPI 3.0 synthesis utility populating Swagger UI with all dynamically registered
 * {@code @AutoRestController} proxy endpoints, concrete framework endpoints, and JWT Bearer
 * security schemes.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-11-08
 */
@Slf4j
public final class OpenApiDynamicPathsUtil {

  private OpenApiDynamicPathsUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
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
    if (OpenApiAnnotationExtractorUtil.isEndpointHidden(proxyInstance, method)) {
      return;
    }
    final String tag = resolveControllerTag(proxyInstance, method);
    final List<String> httpMethods = SpringMvcEndpointBridge.resolveAllHttpMethods(method);
    final PathItem pathItem =
        OpenApiConstant.DYNAMIC_OPENAPI_PATHS.computeIfAbsent(fullPath, k -> new PathItem());
    for (final String verb : httpMethods) {
      final OpenApiOperationRequestDto request =
          OpenApiOperationRequestDto.builder()
              .tag(tag)
              .fullPath(fullPath)
              .method(method)
              .httpVerb(verb)
              .build();
      final Operation operation = buildOperation(request);
      configureOperationForVerb(pathItem, verb, operation);
    }
  }

  /**
   * Resolves a descriptive controller tag name for grouping endpoints in Swagger UI, honoring
   * explicit {@code @Tag} annotations when declared.
   *
   * @param proxyInstance controller instance
   * @param method controller method
   * @return tag name string
   */
  public static String resolveControllerTag(final Object proxyInstance, final Method method) {
    return OpenApiAnnotationExtractorUtil.resolveControllerTag(proxyInstance, method);
  }

  /**
   * Builds an OpenAPI {@link Operation} descriptor honoring Swagger annotations as well as dynamic
   * path and query parameters.
   *
   * @param tag controller group tag
   * @param fullPath full URI path
   * @param method controller method
   * @return configured Operation instance
   */
  public static Operation buildOperation(
      final String tag, final String fullPath, final Method method) {
    return buildOperation(
        OpenApiOperationRequestDto.builder()
            .tag(tag)
            .fullPath(fullPath)
            .method(method)
            .httpVerb(CommonConstant.EMPTY_STRING)
            .build());
  }

  /**
   * Builds an OpenAPI {@link Operation} descriptor honoring HTTP verb uniqueness and Swagger
   * annotations as well as dynamic path and query parameters.
   *
   * @param request operation synthesis request descriptor
   * @return configured Operation instance
   */
  public static Operation buildOperation(final OpenApiOperationRequestDto request) {
    final Method method = request.getMethod();
    final String fullPath = request.getFullPath();
    final Operation operation = new Operation();
    operation.setTags(List.of(request.getTag()));
    operation.setSummary(
        method.getName()
            + OpenApiConstant.SUMMARY_OPEN_PAREN
            + fullPath
            + OpenApiConstant.SUMMARY_CLOSE_PAREN);
    operation.setOperationId(OpenApiParameterSchemaUtil.buildUniqueOperationId(request));
    OpenApiAnnotationExtractorUtil.applyOperationAnnotation(operation, method, fullPath);
    OpenApiParameterSchemaUtil.appendPathParameters(operation, fullPath);
    OpenApiParameterSchemaUtil.appendQueryParameters(operation, method);
    final ApiResponses responses = OpenApiAnnotationExtractorUtil.extractApiResponses(method);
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
    if (Objects.equals(httpVerb, StandardHttpMethodConstant.GET)) {
      pathItem.setGet(operation);
      return;
    }
    if (Objects.equals(httpVerb, StandardHttpMethodConstant.DELETE)) {
      pathItem.setDelete(operation);
      return;
    }
    attachJsonRequestBody(operation);
    if (Objects.equals(httpVerb, StandardHttpMethodConstant.POST)) {
      pathItem.setPost(operation);
      return;
    }
    if (Objects.equals(httpVerb, StandardHttpMethodConstant.PUT)) {
      pathItem.setPut(operation);
      return;
    }
    if (Objects.equals(httpVerb, StandardHttpMethodConstant.PATCH)) {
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
   * Extracts {@code {variable}} placeholders from a URI path.
   *
   * @param fullPath endpoint URI path
   * @return list of variable names in path order
   */
  public static List<String> extractBracedVariables(final String fullPath) {
    return OpenApiParameterSchemaUtil.extractBracedVariables(fullPath);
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
              .version(FrameworkVersionUtil.resolveVersion())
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
    if (!OpenApiParameterSchemaUtil.hasSecurityRequirement(
        openApi, OpenApiConstant.SECURITY_SCHEME_BEARER)) {
      openApi.addSecurityItem(
          new SecurityRequirement().addList(OpenApiConstant.SECURITY_SCHEME_BEARER));
    }

    Paths paths = openApi.getPaths();
    if (Objects.isNull(paths)) {
      paths = new Paths();
      openApi.setPaths(paths);
    }
    for (final Map.Entry<String, PathItem> entry : OpenApiConstant.DYNAMIC_OPENAPI_PATHS.entrySet()) {
      paths.addPathItem(entry.getKey(), entry.getValue());
    }
    OpenApiSchemaSynthesisUtil.populateRegisteredEntitySchemas(openApi);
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
    final Set<OpenAPI> seenBeans = Collections.newSetFromMap(new IdentityHashMap<>());
    final OpenAPI openApi = SpringRuntimeBridge.getBean(applicationContext, OpenAPI.class);
    enrichIfUnseen(seenBeans, openApi);
    try {
      final Map<String, OpenAPI> allBeans =
          SpringRuntimeBridge.createFrameworkContextAdapter(applicationContext)
              .getBeansOfType(OpenAPI.class);
      for (final OpenAPI bean : allBeans.values()) {
        enrichIfUnseen(seenBeans, bean);
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_FAILED_TO_EXTRACT_APPLICATION_CONTEX, ex.getMessage(), ex);
    }
  }

  /**
   * Enriches a discovered {@link OpenAPI} specification instance at most once per identity.
   *
   * @param seenBeans identity tracking set
   * @param openApi target {@link OpenAPI} bean (nullable)
   */
  public static void enrichIfUnseen(final Set<OpenAPI> seenBeans, final OpenAPI openApi) {
    if (Objects.isNull(openApi)) {
      return;
    }
    if (seenBeans.add(openApi)) {
      enrichOpenApiSpecification(openApi);
    }
  }
}
