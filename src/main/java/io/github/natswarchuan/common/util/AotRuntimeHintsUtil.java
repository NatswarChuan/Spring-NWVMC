package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.AotConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoRestController;
import jakarta.persistence.Entity;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aot.hint.RuntimeHints;

/**
 * Pure stateless helper utility registering GraalVM Native Image and Spring AOT runtime hints for
 * dynamic proxies, JPA entities, method signatures, and framework resources.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Slf4j
public final class AotRuntimeHintsUtil {

  private AotRuntimeHintsUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Registers framework core hints, discovered controller proxies, JPA entities, and resource patterns.
   *
   * @param hints Spring AOT {@link RuntimeHints} registry
   * @param classLoader application classLoader used for discovery
   */
  public static void registerAllFrameworkHints(
      final RuntimeHints hints, final ClassLoader classLoader) {
    if (Objects.isNull(hints)) {
      return;
    }
    log.debug(AotConstant.LOG_START_REGISTER_HINTS, classLoader);
    registerCoreFrameworkTypes(hints);
    registerFrameworkResources(hints);
    final Set<String> scanPackages = resolveScanPackages();
    final int controllerCount = registerDiscoveredControllers(hints, scanPackages);
    final int entityCount = registerDiscoveredEntities(hints, scanPackages);
    log.info(AotConstant.LOG_FINISH_REGISTER_HINTS, controllerCount, entityCount);
  }

  /**
   * Registers reflection hints for built-in properties, envelopes, bridges, and exception handlers.
   *
   * @param hints target {@link RuntimeHints}
   */
  public static void registerCoreFrameworkTypes(final RuntimeHints hints) {
    for (final Class<?> coreType : AotConstant.CORE_REFLECTION_TYPES) {
      registerFullReflectionHint(hints, coreType);
    }
  }

  /**
   * Registers classpath resource globs for 20-language i18n bundles, ORM XML, and metadata JSON.
   *
   * @param hints target {@link RuntimeHints}
   */
  public static void registerFrameworkResources(final RuntimeHints hints) {
    hints.resources().registerPattern(AotConstant.RESOURCE_I18N_PATTERN);
    hints.resources().registerPattern(AotConstant.RESOURCE_ORM_XML);
    hints.resources().registerPattern(AotConstant.RESOURCE_CONFIG_METADATA);
    hints.resources().registerPattern(AotConstant.RESOURCE_AUTOCONFIG_IMPORTS);
    hints.resources().registerPattern(AotConstant.RESOURCE_AOT_FACTORIES);
  }

  /**
   * Resolves deduplicated base packages from defaults plus optional {@code spring.nwvmc.aot.scan-packages}.
   *
   * @return ordered set of base package strings
   */
  public static Set<String> resolveScanPackages() {
    final Set<String> packages = new LinkedHashSet<>(AotConstant.DEFAULT_SCAN_PACKAGES);
    final String customPackages = System.getProperty(AotConstant.PROPERTY_AOT_SCAN_PACKAGES);
    if (Objects.isNull(customPackages)) {
      return packages;
    }
    for (final String candidate : customPackages.split(CommonConstant.COMMA_SEPARATOR)) {
      final String trimmed = candidate.trim();
      if (!trimmed.isEmpty()) {
        packages.add(trimmed);
      }
    }
    return packages;
  }

  /**
   * Discovers {@link AutoRestController} types across scan packages and registers JDK proxy and DTO hints.
   *
   * @param hints target {@link RuntimeHints}
   * @param scanPackages base packages to inspect
   * @return total number of registered controller contracts
   */
  public static int registerDiscoveredControllers(
      final RuntimeHints hints, final Set<String> scanPackages) {
    final Set<Class<?>> controllers = new LinkedHashSet<>();
    for (final String basePackage : scanPackages) {
      final List<Class<?>> found =
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedTypes(
              basePackage, AutoRestController.class);
      controllers.addAll(found);
    }
    for (final Class<?> controllerType : controllers) {
      registerControllerGraph(hints, controllerType);
    }
    return controllers.size();
  }

  /**
   * Registers JDK proxy hint, interface methods, and referenced generic/method types for a controller.
   *
   * @param hints target {@link RuntimeHints}
   * @param controllerType controller interface or class annotated with {@link AutoRestController}
   */
  public static void registerControllerGraph(
      final RuntimeHints hints, final Class<?> controllerType) {
    if (Objects.isNull(controllerType)) {
      return;
    }
    if (controllerType.isInterface()) {
      hints.proxies().registerJdkProxy(controllerType);
      hints.reflection().registerType(controllerType, AotConstant.INTERFACE_REFLECTION_CATEGORIES);
    } else {
      registerFullReflectionHint(hints, controllerType);
    }
    registerSuperInterfaceTypeArguments(hints, controllerType);
    for (final Method method : controllerType.getMethods()) {
      registerMethodSignatureTypes(hints, method);
    }
  }

  /**
   * Registers generic type arguments inherited from extended controller contracts (such as entities and IDs).
   *
   * @param hints target {@link RuntimeHints}
   * @param controllerType controller class or interface
   */
  public static void registerSuperInterfaceTypeArguments(
      final RuntimeHints hints, final Class<?> controllerType) {
    for (final Type genericInterface : controllerType.getGenericInterfaces()) {
      registerTypeGraph(hints, genericInterface);
    }
  }

  /**
   * Registers return type and parameter types referenced by an endpoint method for Jackson AOT serialization.
   *
   * @param hints target {@link RuntimeHints}
   * @param method controller endpoint method
   */
  public static void registerMethodSignatureTypes(final RuntimeHints hints, final Method method) {
    registerTypeGraph(hints, method.getGenericReturnType());
    for (final Type paramType : method.getGenericParameterTypes()) {
      registerTypeGraph(hints, paramType);
    }
  }

  /**
   * Recursively registers concrete classes inside parameterized types (e.g. {@code ApiResponse<List<Dto>>}).
   *
   * @param hints target {@link RuntimeHints}
   * @param type Java reflection {@link Type}
   */
  public static void registerTypeGraph(final RuntimeHints hints, final Type type) {
    if (Objects.isNull(type)) {
      return;
    }
    if (type instanceof Class<?> concreteClass) {
      registerFullReflectionHint(hints, concreteClass);
      return;
    }
    if (type instanceof ParameterizedType parameterized) {
      registerTypeGraph(hints, parameterized.getRawType());
      for (final Type typeArg : parameterized.getActualTypeArguments()) {
        registerTypeGraph(hints, typeArg);
      }
      return;
    }
    if (type instanceof WildcardType wildcard) {
      for (final Type upper : wildcard.getUpperBounds()) {
        registerTypeGraph(hints, upper);
      }
      for (final Type lower : wildcard.getLowerBounds()) {
        registerTypeGraph(hints, lower);
      }
    }
  }

  /**
   * Discovers JPA {@link Entity} classes across scan packages and registers full AOT reflection hints.
   *
   * @param hints target {@link RuntimeHints}
   * @param scanPackages base packages to inspect
   * @return total number of discovered entity classes
   */
  public static int registerDiscoveredEntities(
      final RuntimeHints hints, final Set<String> scanPackages) {
    final Set<Class<?>> entities = new LinkedHashSet<>();
    for (final String basePackage : scanPackages) {
      final List<Class<?>> found =
          PureJavaClasspathScannerUtil.scanPackageForAnnotatedClasses(basePackage, Entity.class);
      entities.addAll(found);
    }
    for (final Class<?> entityClass : entities) {
      registerFullReflectionHint(hints, entityClass);
    }
    return entities.size();
  }

  /**
   * Registers full constructor, method, and field reflection hints when the target class is eligible.
   *
   * @param hints target {@link RuntimeHints}
   * @param targetClass candidate class
   */
  public static void registerFullReflectionHint(
      final RuntimeHints hints, final Class<?> targetClass) {
    if (Objects.isNull(targetClass)) {
      return;
    }
    if (targetClass.isPrimitive()) {
      return;
    }
    if (targetClass.getName().startsWith(AotConstant.PREFIX_JAVA_PACKAGE)) {
      return;
    }
    hints.reflection().registerType(targetClass, AotConstant.FULL_REFLECTION_CATEGORIES);
  }
}
