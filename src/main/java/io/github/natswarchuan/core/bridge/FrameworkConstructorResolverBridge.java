package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.AopTargetProxyabilityValidatorUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge registering a {@code SmartInstantiationAwareBeanPostProcessor} JDK
 * dynamic proxy that resolves the primary DI constructor for multi-constructor framework {@code
 * @AutoComponent} / {@code @AutoService} beans during Spring AOT and runtime startup.
 *
 * <p>Contains zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-22
 */
@Slf4j
public final class FrameworkConstructorResolverBridge {

  private FrameworkConstructorResolverBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Registers the dynamic constructor-resolution {@code SmartInstantiationAwareBeanPostProcessor}
   * on {@code beanFactory} when supported by the host Spring container.
   *
   * @param beanFactory host ConfigurableBeanFactory or BeanDefinitionRegistry
   */
  public static void registerConstructorResolverPostProcessor(final Object beanFactory) {
    if (Objects.isNull(beanFactory)) {
      return;
    }
    try {
      final Class<?> smartInterface =
          ReflectionMetadataCacheUtil.resolveClass(
              BridgeConstant.CLASS_SMART_INSTANTIATION_AWARE_BPP);
      final Class<?> bppInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_BEAN_POST_PROCESSOR);
      if (Objects.isNull(smartInterface)) {
        return;
      }
      if (Objects.isNull(bppInterface)) {
        return;
      }
      final Method addBpp =
          ReflectionMetadataCacheUtil.resolveMethod(
              beanFactory.getClass(), BridgeConstant.METHOD_ADD_BEAN_POST_PROCESSOR, bppInterface);
      if (Objects.isNull(addBpp)) {
        return;
      }
      final Object proxy =
          Proxy.newProxyInstance(
              smartInterface.getClassLoader(),
              new Class<?>[] {smartInterface},
              (targetProxy, method, args) -> dispatchPostProcessorCall(targetProxy, method, args));
      addBpp.invoke(beanFactory, proxy);
    } catch (final Exception ex) {
      log.debug(BridgeConstant.LOG_CONSTRUCTOR_RESOLVER_BPP_SKIPPED, ex.getMessage(), ex);
    }
  }

  /**
   * Dispatches invocations on the dynamic {@code SmartInstantiationAwareBeanPostProcessor} proxy.
   *
   * @param proxy dynamic proxy instance
   * @param method invoked interface method
   * @param args invocation arguments (nullable)
   * @return pass-through bean reference, candidate constructor array, or default flag
   */
  public static Object dispatchPostProcessorCall(
      final Object proxy, final Method method, final Object[] args) {
    final String methodName = method.getName();
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      return handleStandardObjectMethod(proxy, methodName, args);
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_DETERMINE_CANDIDATE_CONSTRUCTORS)) {
      return handleCandidateConstructorLookup(args);
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_POST_PROCESS_BEFORE_INSTANTIATION)) {
      validateHostAopTargetBeforeInstantiation(args);
      return null;
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_POST_PROCESS_AFTER_INSTANTIATION)) {
      return Boolean.TRUE;
    }
    if (isPassThroughFirstArgMethod(methodName)) {
      return extractFirstArgOrNull(args);
    }
    return null;
  }

  /** Handles {@code equals}, {@code hashCode}, and {@code toString} on the proxy instance. */
  public static Object handleStandardObjectMethod(
      final Object proxy, final String methodName, final Object[] args) {
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(proxy, args);
    }
    return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(
        proxy, BridgeConstant.PROXY_LABEL_CONSTRUCTOR_RESOLVER_BPP, methodName);
  }

  /** Resolves candidate constructors when invoked with a valid {@link Class} argument. */
  public static Constructor<?>[] handleCandidateConstructorLookup(final Object[] args) {
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length == CommonConstant.ZERO) {
      return null;
    }
    if (!(args[CommonConstant.ZERO] instanceof Class<?> beanClass)) {
      return null;
    }
    return selectCandidateConstructors(beanClass);
  }

  /** Returns {@code true} for post-processor hooks that must pass argument 0 through unchanged. */
  public static boolean isPassThroughFirstArgMethod(final String methodName) {
    if (Objects.equals(methodName, BridgeConstant.METHOD_POST_PROCESS_BEFORE_INIT)) {
      return true;
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_POST_PROCESS_AFTER_INIT)) {
      return true;
    }
    if (Objects.equals(methodName, BridgeConstant.METHOD_GET_EARLY_BEAN_REFERENCE)) {
      return true;
    }
    return Objects.equals(methodName, BridgeConstant.METHOD_POST_PROCESS_PROPERTIES);
  }

  /** Safely extracts {@code args[0]} or returns {@code null} when arguments are absent. */
  public static Object extractFirstArgOrNull(final Object[] args) {
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length == CommonConstant.ZERO) {
      return null;
    }
    return args[CommonConstant.ZERO];
  }

  /** Rejects non-proxyable {@code final} host beans carrying framework AOP annotations. */
  public static void validateHostAopTargetBeforeInstantiation(final Object[] args) {
    if (Objects.isNull(args)) {
      return;
    }
    if (args.length == CommonConstant.ZERO) {
      return;
    }
    if (!(args[CommonConstant.ZERO] instanceof Class<?> beanClass)) {
      return;
    }
    final String name = beanClass.getName();
    if (name.startsWith(BridgeConstant.PREFIX_JAVA_DOT)) {
      return;
    }
    if (name.startsWith(BridgeConstant.PREFIX_SPRING_DOT)) {
      return;
    }
    if (name.startsWith(CommonConstant.BASE_SCAN_PACKAGE)) {
      return;
    }
    AopTargetProxyabilityValidatorUtil.assertProxyableAopTarget(beanClass);
  }

  /**
   * Selects the single widest injectable public constructor for multi-constructor framework beans
   * inside {@link CommonConstant#BASE_SCAN_PACKAGE}, leaving all other beans untouched.
   *
   * @param beanClass candidate Spring bean class
   * @return single-element constructor array, or {@code null} to defer to Spring defaults
   */
  public static Constructor<?>[] selectCandidateConstructors(final Class<?> beanClass) {
    if (Objects.isNull(beanClass)) {
      return null;
    }
    if (!beanClass.getName().startsWith(CommonConstant.BASE_SCAN_PACKAGE)) {
      return null;
    }
    final Constructor<?>[] constructors = beanClass.getConstructors();
    if (constructors.length <= CommonConstant.ONE) {
      return null;
    }
    final Constructor<?> selected = findWidestInjectableConstructor(constructors);
    if (Objects.isNull(selected)) {
      return null;
    }
    log.debug(LogConstant.FINISH_METHOD_WITH_RESULT, beanClass.getSimpleName(), selected.getParameterCount());
    return new Constructor<?>[] {selected};
  }

  /** Returns the unique widest constructor with only injectable bean parameter types, or null. */
  public static Constructor<?> findWidestInjectableConstructor(
      final Constructor<?>[] constructors) {
    Constructor<?> best = null;
    int bestParamCount = CommonConstant.NEGATIVE_ONE;
    boolean tied = false;
    for (final Constructor<?> ctor : constructors) {
      if (!hasOnlyInjectableBeanParameters(ctor)) {
        continue;
      }
      final int paramCount = ctor.getParameterCount();
      if (paramCount > bestParamCount) {
        best = ctor;
        bestParamCount = paramCount;
        tied = false;
        continue;
      }
      if (paramCount == bestParamCount) {
        tied = true;
      }
    }
    if (tied) {
      return null;
    }
    return best;
  }

  /** Checks that every constructor parameter type is an injectable Spring bean (no scalars). */
  public static boolean hasOnlyInjectableBeanParameters(final Constructor<?> ctor) {
    for (final Class<?> paramType : ctor.getParameterTypes()) {
      if (isNonInjectableScalarType(paramType)) {
        return false;
      }
    }
    return true;
  }

  /** Returns {@code true} for primitives, boxed scalars, {@link Object}, and {@link String}. */
  public static boolean isNonInjectableScalarType(final Class<?> type) {
    if (type.isPrimitive()) {
      return true;
    }
    if (Objects.equals(type, Object.class)) {
      return true;
    }
    if (Objects.equals(type, String.class)) {
      return true;
    }
    if (Objects.equals(type, Boolean.class)) {
      return true;
    }
    if (Objects.equals(type, Integer.class)) {
      return true;
    }
    if (Objects.equals(type, Long.class)) {
      return true;
    }
    if (Objects.equals(type, Double.class)) {
      return true;
    }
    if (Objects.equals(type, Float.class)) {
      return true;
    }
    if (Objects.equals(type, Short.class)) {
      return true;
    }
    if (Objects.equals(type, Byte.class)) {
      return true;
    }
    return Objects.equals(type, Character.class);
  }
}
