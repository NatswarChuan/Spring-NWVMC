package io.github.natswarchuan.core.proxy;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.NamingConventionUtil;
import io.github.natswarchuan.core.annotation.AutoRestController;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import io.github.natswarchuan.core.bridge.SpringMvcEndpointBridgeHelper;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Proxy;
import java.lang.reflect.Type;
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
    if (Objects.nonNull(dependenciesHelper.getDiagnosticsHelper())) {
      dependenciesHelper.getDiagnosticsHelper().validateEntityClass(entityClass);
    }
    final String basePath = resolveControllerBasePath(controllerInterface, entityClass);

    final ControllerProxyInvocationHandler<?> invocationHandler =
        new ControllerProxyInvocationHandler(
            controllerInterface,
            entityClass,
            dependenciesHelper
        );

    final C proxyInstance = (C) Proxy.newProxyInstance(
        controllerInterface.getClassLoader(),
        new Class<?>[]{controllerInterface},
        invocationHandler
    );

    registerAllProxyEndpoints(controllerInterface, proxyInstance, basePath);
    if (Objects.nonNull(dependenciesHelper.getDevStudioRegistryHelper())) {
      dependenciesHelper.getDevStudioRegistryHelper().registerController(basePath, entityClass.getSimpleName());
    }
    log.info(
        LogConstant.REGISTER_PROXY_CONTROLLER,
        controllerInterface.getSimpleName(),
        entityClass.getSimpleName(),
        basePath
    );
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
    final AutoRestController annotation = controllerInterface.getAnnotation(
        AutoRestController.class
    );
    if (Objects.nonNull(annotation)) {
      final String basePath = annotation.basePath();
      if (isNonBlankPath(basePath)) {
        return basePath.trim();
      }
    }
    return NamingConventionUtil.toPluralKebabCase(entityClass.getSimpleName());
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
   * Extracts generic entity type from controller interface hierarchy.
   *
   * @param <T> entity type
   * @param controllerInterface controller interface
   * @return generic entity class or null
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <T> Class<T> extractGenericEntityType(final Class<?> controllerInterface) {
    for (final Type genericInterface : controllerInterface.getGenericInterfaces()) {
      if (genericInterface instanceof ParameterizedType parameterizedType) {
        final Type[] actualTypeArguments = parameterizedType.getActualTypeArguments();
        if (actualTypeArguments.length > CommonConstant.ZERO) {
          final Type firstArg = actualTypeArguments[CommonConstant.ZERO];
          if (firstArg instanceof Class<?> clazz) {
            return (Class<T>) clazz;
          }
        }
      }
    }
    return null;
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
    log.info("Inspecting {} methods for controller {}", methods.length, controllerInterface.getSimpleName());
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
   * Registers a single method mapping using SpringMvcEndpointBridgeHelper.
   *
   * @param <C> controller interface type
   * @param proxyInstance proxy instance
   * @param basePath base URL path
   * @param method method descriptor
   */
  public <C> void registerSingleMethodMappingIfPresent(
      final C proxyInstance,
      final String basePath,
      final Method method) {
    Object mappingHandler = null;
    if (Objects.nonNull(this.frameworkContext)) {
      mappingHandler = this.frameworkContext.getBean("requestMappingHandlerMapping");
      if (Objects.isNull(mappingHandler)) {
        try {
          final Class<?> mappingClass = Class.forName(
              io.github.natswarchuan.common.constant.BridgeConstant.CLASS_REQUEST_MAPPING_HANDLER_MAPPING
          );
          mappingHandler = this.frameworkContext.getBean(mappingClass);
        } catch (final Exception ignored) {
          // RequestMappingHandlerMapping class not present
        }
      }
    }
    if (Objects.isNull(mappingHandler)) {
      log.warn("requestMappingHandlerMapping Bean NOT FOUND in context for basePath={}", basePath);
    }
    SpringMvcEndpointBridgeHelper.registerEndpoint(
        mappingHandler,
        proxyInstance,
        basePath,
        method
    );
  }
}
