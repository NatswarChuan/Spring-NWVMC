package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.AotConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.I18nContextConstant;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.aot.hint.RuntimeHints;

/**
 * Pure stateless helper utility registering GraalVM Native Image and Spring AOT runtime hints for
 * dynamic proxies, JPA entities, nested DTO graphs, bridge classes, and framework resources.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-11-15
 */
@Slf4j
public final class AotRuntimeHintsUtil {

  private AotRuntimeHintsUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Registers framework hints, proxy tuples, bridges, controllers, entities, and resources. */
  public static void registerAllFrameworkHints(
      final RuntimeHints hints, final ClassLoader classLoader) {
    if (Objects.isNull(hints)) {
      return;
    }
    log.debug(AotConstant.LOG_START_REGISTER_HINTS, classLoader);
    registerCoreFrameworkTypes(hints);
    registerFrameworkProxyHints(hints, classLoader);
    registerBridgeReflectionHints(hints, classLoader);
    registerFrameworkResources(hints);
    final Set<String> scanPackages = resolveScanPackages();
    final int controllerCount = registerDiscoveredControllers(hints, scanPackages, classLoader);
    final int entityCount = registerDiscoveredEntities(hints, scanPackages, classLoader);
    registerHostBeansAndReferencedTypes(hints, scanPackages, classLoader);
    log.info(AotConstant.LOG_FINISH_REGISTER_HINTS, controllerCount, entityCount);
  }

  /** Registers reflection hints for built-in properties, envelopes, aspects, and handlers. */
  public static void registerCoreFrameworkTypes(final RuntimeHints hints) {
    for (final Class<?> coreType : AotConstant.CORE_REFLECTION_TYPES) {
      registerFullReflectionHint(hints, coreType);
    }
  }

  /** Registers JDK dynamic proxy hints for all infrastructure proxy interface tuples. */
  public static void registerFrameworkProxyHints(
      final RuntimeHints hints, final ClassLoader classLoader) {
    for (final List<String> tupleNames : AotConstant.PROXY_INTERFACE_TUPLES) {
      final Class<?>[] resolved = resolveProxyTupleClasses(tupleNames, classLoader);
      if (resolved.length == tupleNames.size()) {
        hints.proxies().registerJdkProxy(resolved);
      }
    }
  }

  /** Resolves all interface classes of a proxy tuple without initializing target types. */
  public static Class<?>[] resolveProxyTupleClasses(
      final List<String> tupleNames, final ClassLoader classLoader) {
    final Set<Class<?>> resolved = new LinkedHashSet<>();
    for (final String name : tupleNames) {
      final Class<?> type = ReflectionMetadataCacheUtil.resolveClassNoInit(name, classLoader);
      if (Objects.isNull(type)) {
        return new Class<?>[CommonConstant.ZERO];
      }
      resolved.add(type);
    }
    return resolved.toArray(new Class<?>[CommonConstant.ZERO]);
  }

  /** Registers reflection hints for Spring, Security, and Tomcat internal bridge classes. */
  public static void registerBridgeReflectionHints(
      final RuntimeHints hints, final ClassLoader classLoader) {
    for (final String className : AotConstant.BRIDGE_REFLECTION_CLASS_NAMES) {
      registerFullReflectionHint(
          hints, ReflectionMetadataCacheUtil.resolveClassNoInit(className, classLoader));
    }
  }

  /** Registers classpath resource globs and bundle names for i18n, ORM XML, and AOT index. */
  public static void registerFrameworkResources(final RuntimeHints hints) {
    hints.resources().registerPattern(AotConstant.RESOURCE_I18N_PATTERN);
    hints.resources().registerResourceBundle(I18nContextConstant.RESOURCE_BUNDLE_NAME);
    hints.resources().registerPattern(AotConstant.RESOURCE_ORM_XML);
    hints.resources().registerPattern(AotConstant.RESOURCE_CONFIG_METADATA);
    hints.resources().registerPattern(AotConstant.RESOURCE_ADDITIONAL_CONFIG_METADATA);
    hints.resources().registerPattern(AotConstant.RESOURCE_AUTOCONFIG_IMPORTS);
    hints.resources().registerPattern(AotConstant.RESOURCE_AOT_FACTORIES);
    hints.resources().registerPattern(AotConstant.RESOURCE_SPRING_FACTORIES);
    hints.resources().registerPattern(AotConstant.RESOURCE_AOT_INDEX);
  }

  /** Resolves deduplicated base packages from defaults plus {@code spring.nwvmc.aot.scan-packages}. */
  public static Set<String> resolveScanPackages() {
    return AotDiscoveryScanUtil.resolveScanPackages();
  }

  /** Discovers {@code @AutoRestController} types using the TCCL and registers proxy/DTO hints. */
  public static int registerDiscoveredControllers(
      final RuntimeHints hints, final Set<String> scanPackages) {
    return registerDiscoveredControllers(
        hints, scanPackages, Thread.currentThread().getContextClassLoader());
  }

  /** Discovers {@code @AutoRestController} types using {@code classLoader} and registers hints. */
  public static int registerDiscoveredControllers(
      final RuntimeHints hints, final Set<String> scanPackages, final ClassLoader classLoader) {
    final Set<Class<?>> controllers =
        AotDiscoveryScanUtil.discoverControllers(scanPackages, classLoader);
    for (final Class<?> controllerType : controllers) {
      registerControllerGraph(hints, controllerType);
    }
    return controllers.size();
  }

  /** Registers JDK proxy hint, interface methods, and referenced generic/method types. */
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

  /** Registers generic type arguments inherited from extended controller contracts. */
  public static void registerSuperInterfaceTypeArguments(
      final RuntimeHints hints, final Class<?> controllerType) {
    for (final Type genericInterface : controllerType.getGenericInterfaces()) {
      registerTypeGraph(hints, genericInterface);
    }
  }

  /** Registers return type and parameter types referenced by an endpoint method. */
  public static void registerMethodSignatureTypes(final RuntimeHints hints, final Method method) {
    registerTypeGraph(hints, method.getGenericReturnType());
    for (final Type paramType : method.getGenericParameterTypes()) {
      registerTypeGraph(hints, paramType);
    }
  }

  /** Recursively registers concrete classes, nested DTO fields, arrays, and bounds. */
  public static void registerTypeGraph(final RuntimeHints hints, final Type type) {
    AotTypeGraphHintsUtil.registerTypeGraph(hints, type);
  }

  /** Cycle-safe recursive traversal registering concrete classes, nested fields, and bounds. */
  public static void registerTypeGraphVisited(
      final RuntimeHints hints, final Type type, final Set<Type> visited) {
    AotTypeGraphHintsUtil.registerTypeGraphVisited(hints, type, visited);
  }

  /** Handles wildcard, type variable, and generic array bounds. */
  public static void registerComplexTypeBounds(
      final RuntimeHints hints, final Type type, final Set<Type> visited) {
    AotTypeGraphHintsUtil.registerComplexTypeBounds(hints, type, visited);
  }

  /** Registers a concrete class, its array component type, superclass, and non-JDK DTO fields. */
  public static void registerClassAndNestedFields(
      final RuntimeHints hints, final Class<?> concreteClass, final Set<Type> visited) {
    AotTypeGraphHintsUtil.registerClassAndNestedFields(hints, concreteClass, visited);
  }

  /** Discovers JPA types using the TCCL and registers type-graph hints. */
  public static int registerDiscoveredEntities(
      final RuntimeHints hints, final Set<String> scanPackages) {
    return registerDiscoveredEntities(
        hints, scanPackages, Thread.currentThread().getContextClassLoader());
  }

  /** Discovers JPA types using {@code classLoader} and registers type-graph hints. */
  public static int registerDiscoveredEntities(
      final RuntimeHints hints, final Set<String> scanPackages, final ClassLoader classLoader) {
    final Set<Class<?>> entities = AotDiscoveryScanUtil.discoverJpaTypes(scanPackages, classLoader);
    for (final Class<?> entityClass : entities) {
      registerTypeGraph(hints, entityClass);
    }
    return entities.size();
  }

  /** Registers host beans and controller-referenced types using the TCCL. */
  public static void registerHostBeansAndReferencedTypes(
      final RuntimeHints hints, final Set<String> scanPackages) {
    registerHostBeansAndReferencedTypes(
        hints, scanPackages, Thread.currentThread().getContextClassLoader());
  }

  /** Registers host beans and controller-referenced types using {@code classLoader}. */
  public static void registerHostBeansAndReferencedTypes(
      final RuntimeHints hints, final Set<String> scanPackages, final ClassLoader classLoader) {
    for (final Class<?> beanClass :
        AotDiscoveryScanUtil.discoverManagedHostBeans(scanPackages, classLoader)) {
      registerTypeGraph(hints, beanClass);
    }
    for (final Class<?> refType :
        AotDiscoveryScanUtil.discoverControllerReferencedTypes(
            AotDiscoveryScanUtil.discoverControllers(scanPackages, classLoader))) {
      registerTypeGraph(hints, refType);
    }
  }

  /** Reflectively registers discovered host hints from an AOT {@code GenerationContext}. */
  public static void registerHintsFromContext(
      final Object generationContext, final Set<String> basePackages) {
    if (Objects.isNull(generationContext)) {
      return;
    }
    try {
      final Method getHints =
          ReflectionMetadataCacheUtil.resolveMethod(
              generationContext.getClass(), AotConstant.METHOD_GET_RUNTIME_HINTS);
      if (Objects.isNull(getHints)) {
        return;
      }
      final Object rawHints = getHints.invoke(generationContext);
      if (rawHints instanceof RuntimeHints hints) {
        registerDiscoveredControllers(hints, basePackages);
        registerDiscoveredEntities(hints, basePackages);
        registerHostBeansAndReferencedTypes(hints, basePackages);
      }
    } catch (final Exception ex) {
      log.debug(AotConstant.LOG_AOT_INDEX_IO_ERROR, AotConstant.METHOD_GET_RUNTIME_HINTS, ex.getMessage());
    }
  }

  /** Registers full constructor, method, and field reflection hints when eligible. */
  public static void registerFullReflectionHint(
      final RuntimeHints hints, final Class<?> targetClass) {
    AotTypeGraphHintsUtil.registerFullReflectionHint(hints, targetClass);
  }
}
