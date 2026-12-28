package io.github.natswarchuan.core.proxy.helper;

import io.github.natswarchuan.common.util.EntityBeanMergeUtil;
import io.github.natswarchuan.common.util.EntityFailFastValidatorUtil;
import io.github.natswarchuan.common.util.OpenApiSchemaSynthesisUtil;
import io.github.natswarchuan.common.util.StartupDiagnosticsUtil;
import io.github.natswarchuan.core.proxy.handler.ControllerProxyInvocationHandler;
import io.github.natswarchuan.common.constant.ApiEndpointConstant;
import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.NamingConventionUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.SpringMvcEndpointBridge;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.core.util.EndpointFeatureAliasUtil;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Proxy;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java helper initializing Java Dynamic Proxy instances ({@link Proxy#newProxyInstance}) for controller
 * interfaces marked with {@link AutoRestController} and binding RESTful endpoints into host Spring MVC.
 *
 * <p>Contains zero compile-time Spring WebMVC imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-06
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicControllerProxyRegistrarHelper {

  private final EntityMetadataIntrospectorHelper metadataIntrospectorHelper;
  private final RuntimeContext frameworkContext;
  private final ProxyInvocationDependenciesHelper dependenciesHelper;

  /**
   * Initializes a Java Dynamic Proxy for the given controller interface and registers all its endpoints.
   *
   * @param <C> controller interface type
   * @param controllerInterface controller interface class (e.g. {@code ProductController.class})
   * @return proxy controller instance
   */
  @SuppressWarnings({CommonConstant.SUPPRESS_UNCHECKED, CommonConstant.SUPPRESS_RAWTYPES})
  public <C> C createAndRegisterControllerProxy(final Class<C> controllerInterface) {
    Objects.requireNonNull(controllerInterface);
    final Class<?> entityClass = resolveTargetEntityClass(controllerInterface);
    StartupDiagnosticsUtil.assertEntityCompliant(
        entityClass, dependenciesHelper.getDiagnosticsHelper());
    EntityFailFastValidatorUtil.validateControllerAnnotations(controllerInterface);
    EntityFailFastValidatorUtil.validateEntityAnnotations(entityClass);
    final String basePath = resolveControllerBasePath(controllerInterface, entityClass);

    final ControllerProxyInvocationHandler<?> invocationHandler =
        new ControllerProxyInvocationHandler(controllerInterface, entityClass, dependenciesHelper);
    final C proxyInstance = (C) Proxy.newProxyInstance(
        controllerInterface.getClassLoader(), new Class<?>[]{controllerInterface}, invocationHandler);

    registerAllProxyEndpoints(controllerInterface, proxyInstance, basePath);
    OpenApiSchemaSynthesisUtil.registerSchemaClass(entityClass);
    if (Objects.nonNull(dependenciesHelper.getDevStudioRegistryHelper())) {
      dependenciesHelper.getDevStudioRegistryHelper().registerController(basePath, entityClass.getSimpleName());
    }
    log.info(
        LogConstant.REGISTER_PROXY_CONTROLLER, controllerInterface.getSimpleName(), entityClass.getSimpleName(), basePath);
    return proxyInstance;
  }

  /**
   * Resolves target entity class from controller interface name or generic type.
   *
   * @param <T> entity type
   * @param controllerInterface controller interface
   * @return target entity class
   */
  public <T> Class<T> resolveTargetEntityClass(final Class<?> controllerInterface) {
    final AutoRestController annotation = controllerInterface.getAnnotation(
        AutoRestController.class
    );
    if (hasExplicitEntityName(annotation)) {
      return metadataIntrospectorHelper.resolveEntityClassByName(annotation.entityName());
    }
    final Class<T> genericEntity = extractGenericEntityType(controllerInterface);
    if (Objects.nonNull(genericEntity)) {
      return genericEntity;
    }
    return metadataIntrospectorHelper.resolveEntityClassByName(controllerInterface.getSimpleName());
  }

  /**
   * Checks if annotation has explicit entityName declared.
   *
   * @param annotation annotation instance
   * @return true if entityName is not blank
   */
  public boolean hasExplicitEntityName(final AutoRestController annotation) {
    if (Objects.isNull(annotation)) {
      return false;
    }
    final String name = annotation.entityName();
    if (Objects.isNull(name)) {
      return false;
    }
    return !name.trim().isEmpty();
  }

  /**
   * Resolves controller base path.
   *
   * @param controllerInterface controller interface
   * @param entityClass target entity class
   * @return base path URL string
   */
  public String resolveControllerBasePath(
      final Class<?> controllerInterface,
      final Class<?> entityClass) {
    final String customPath = extractCustomBasePath(controllerInterface);
    if (Objects.nonNull(customPath)) {
      return NamingConventionUtil.normalizeBasePathPrefix(customPath);
    }
    return NamingConventionUtil.buildRestEndpointPath(
        entityClass.getSimpleName(), resolveConfiguredBasePathPrefix());
  }

  /**
   * Resolves the global configured {@code base-path-prefix} property or falls back to {@code
   * /api/v1}.
   *
   * @return configured base-path prefix
   */
  public String resolveConfiguredBasePathPrefix() {
    if (Objects.isNull(this.frameworkContext)) {
      return ApiEndpointConstant.API_V1_BASE;
    }
    final ControllerToApiProperties props =
        this.frameworkContext.getBean(ControllerToApiProperties.class);
    if (Objects.isNull(props)) {
      return ApiEndpointConstant.API_V1_BASE;
    }
    return props.getBasePathPrefix();
  }

  /**
   * Extracts custom basePath from {@link AutoRestController} when present and non-blank.
   *
   * @param controllerInterface controller interface
   * @return trimmed custom basePath or {@code null}
   */
  public String extractCustomBasePath(final Class<?> controllerInterface) {
    final AutoRestController annotation =
        controllerInterface.getAnnotation(AutoRestController.class);
    return EndpointFeatureAliasUtil.resolveCustomBasePath(annotation, controllerInterface);
  }

  /**
   * Checks if a basePath string is non-null and not blank.
   *
   * @param basePath candidate basePath
   * @return true if non-blank
   */
  public boolean isNonBlankPath(final String basePath) {
    if (Objects.isNull(basePath)) {
      return false;
    }
    return !basePath.trim().isEmpty();
  }

  /**
   * Recursively extracts generic entity type from a controller interface and its extended
   * capability interfaces (e.g. {@code AutoApiController<E>}, {@code AutoReadApi<E>}).
   *
   * @param <T> entity type
   * @param controllerInterface controller interface
   * @return generic entity class or {@code null}
   */
  public <T> Class<T> extractGenericEntityType(final Class<?> controllerInterface) {
    return EntityBeanMergeUtil.resolveGenericEntityFromHierarchy(controllerInterface);
  }

  /**
   * Extracts the first parameterized type argument as a concrete {@link Class} if present.
   *
   * @param <T> expected class type
   * @param parameterizedType generic interface descriptor
   * @return resolved {@link Class} or {@code null}
   */
  public <T> Class<T> extractFirstClassArgument(final ParameterizedType parameterizedType) {
    return EntityBeanMergeUtil.extractFirstClassArgumentFromType(parameterizedType);
  }

  /**
   * Registers all endpoint methods declared on the proxy interface.
   *
   * @param <C> controller interface type
   * @param controllerInterface controller interface
   * @param proxyInstance dynamic proxy instance
   * @param basePath base path
   */
  public <C> void registerAllProxyEndpoints(
      final Class<C> controllerInterface,
      final C proxyInstance,
      final String basePath) {
    final Method[] methods = controllerInterface.getMethods();
    log.info(CommonConstant.STR_INSPECTING_METHODS_FOR_CONTROLLER, methods.length, controllerInterface.getSimpleName());
    for (final Method method : methods) {
      if (isEndpointPermitted(controllerInterface, method)) {
        registerSingleMethodMappingIfPresent(proxyInstance, basePath, method);
      }
    }
  }

  /**
   * Checks if endpoint method is enabled.
   *
   * @param controllerInterface controller interface class
   * @param method target method
   * @return true if permitted
   */
  public boolean isEndpointPermitted(final Class<?> controllerInterface, final Method method) {
    if (Objects.isNull(dependenciesHelper.getEndpointFeatureFilterHelper())) {
      return true;
    }
    return dependenciesHelper.getEndpointFeatureFilterHelper().isEndpointEnabled(controllerInterface, method);
  }

  /**
   * Registers a single method mapping using SpringMvcEndpointBridge.
   *
   * @param <C> controller interface type
   * @param proxyInstance proxy instance
   * @param basePath base URL path
   * @param method method descriptor
   */
  public <C> void registerSingleMethodMappingIfPresent(
      final C proxyInstance, final String basePath, final Method method) {
    final Object mappingHandler = resolveMappingHandler(basePath);
    SpringMvcEndpointBridge.registerEndpoint(
        io.github.natswarchuan.core.bridge.dto.MvcEndpointBindingDto.builder()
            .handlerMapping(mappingHandler)
            .proxyInstance(proxyInstance)
            .basePath(basePath)
            .method(method)
            .build());
  }

  /**
   * Resolves Spring {@code RequestMappingHandlerMapping} bean from runtime context using cached
   * reflection metadata.
   *
   * @param basePath base URL path for warning diagnostics
   * @return mapping handler bean or {@code null}
   */
  public Object resolveMappingHandler(final String basePath) {
    if (Objects.isNull(this.frameworkContext)) {
      log.warn(CommonConstant.STR_REQUEST_MAPPING_HANDLER_MAPPING_BEAN, basePath);
      return null;
    }
    Object mappingHandler =
        this.frameworkContext.getBean(CommonConstant.STR_REQUEST_MAPPING_HANDLER_MAPPING);
    if (Objects.nonNull(mappingHandler)) {
      return mappingHandler;
    }
    final Class<?> mappingClass = ReflectionMetadataCacheUtil.resolveClass(
        BridgeConstant.CLASS_REQUEST_MAPPING_HANDLER_MAPPING);
    if (Objects.nonNull(mappingClass)) {
      mappingHandler = this.frameworkContext.getBean(mappingClass);
    }
    if (Objects.isNull(mappingHandler)) {
      log.warn(CommonConstant.STR_REQUEST_MAPPING_HANDLER_MAPPING_BEAN, basePath);
    }
    return mappingHandler;
  }
}
