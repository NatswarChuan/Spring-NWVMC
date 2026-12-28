package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.bridge.dto.BridgeWiringContextDto;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge executing Spring Boot {@code Binder} property binding and fail-fast
 * exception unwrapping without bloating {@link PureJavaPropertiesBinderBridge}.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Slf4j
public final class PropertyBinderReflectionBridge {

  private PropertyBinderReflectionBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Binds a configuration properties class directly from a Spring {@code Environment} or falls back
   * to its default constructor.
   *
   * @param <T> properties type
   * @param environment host Environment (nullable)
   * @param prefix property prefix
   * @param targetClass target properties class
   * @return bound or default properties instance
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> T bindPropertiesFromEnvironmentOrDefault(
      final Object environment, final String prefix, final Class<T> targetClass) {
    if (Objects.isNull(environment)) {
      return instantiateQuietly(targetClass);
    }
    final Class<?> binderClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_BINDER);
    if (Objects.isNull(binderClass)) {
      return instantiateQuietly(targetClass);
    }
    return invokeSpringBinderOrFailFast(
        BridgeWiringContextDto.builder()
            .target(environment)
            .primaryClass(binderClass)
            .name(prefix)
            .secondaryClass(targetClass)
            .build());
  }

  /**
   * Executes Spring Boot property binding against the host environment and fails fast with
   * {@link InvalidConfigurationException} when property coercion or validation rejects config.
   *
   * @param <T> properties type
   * @param ctx wiring descriptor carrying environment, binderClass, prefix, and targetClass
   * @return bound or default properties instance
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> T invokeSpringBinderOrFailFast(final BridgeWiringContextDto ctx) {
    final String prefix = ctx.getName();
    final Class<T> targetClass = (Class<T>) ctx.getSecondaryClass();
    final Class<?> binderClass = ctx.getPrimaryClass();
    try {
      final Class<?> envClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_ENVIRONMENT);
      final Object binder =
          ReflectionMetadataCacheUtil.resolveMethod(binderClass, CommonConstant.GETTER_PREFIX, envClass)
              .invoke(null, ctx.getTarget());
      final Object bound =
          ReflectionMetadataCacheUtil.resolveMethod(
                  binderClass, CommonConstant.STR_BIND_OR_CREATE, String.class, Class.class)
              .invoke(binder, prefix, targetClass);
      if (Objects.nonNull(bound)) {
        return (T) bound;
      }
      return instantiateQuietly(targetClass);
    } catch (final InvocationTargetException ex) {
      final Throwable cause = resolveCauseOrSelf(ex);
      log.error(CommonConstant.LOG_PROPERTY_BINDING_FAILED, prefix, cause.getMessage(), cause);
      throw new InvalidConfigurationException(
          CommonConstant.ERR_PROPERTY_BINDING_FAILED,
          String.format(
              CommonConstant.MSG_PROPERTY_BINDING_FAILED, prefix, cause.getMessage()));
    } catch (final Exception ex) {
      log.error(CommonConstant.LOG_PROPERTY_BINDING_FAILED, prefix, ex.getMessage(), ex);
      throw new InvalidConfigurationException(
          CommonConstant.ERR_PROPERTY_BINDING_FAILED,
          String.format(CommonConstant.MSG_PROPERTY_BINDING_FAILED, prefix, ex.getMessage()));
    }
  }

  /** Extracts target cause from {@link InvocationTargetException} when present. */
  public static Throwable resolveCauseOrSelf(final InvocationTargetException ex) {
    final Throwable target = ex.getTargetException();
    if (Objects.nonNull(target)) {
      return target;
    }
    return ex;
  }

  /** Instantiates {@code targetClass} via cached no-arg constructor or returns {@code null}. */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> T instantiateQuietly(final Class<T> targetClass) {
    try {
      final Constructor<?> ctor = ReflectionMetadataCacheUtil.resolveConstructor(targetClass);
      if (Objects.nonNull(ctor)) {
        return (T) ctor.newInstance();
      }
    } catch (final Exception ignored) {
      return null;
    }
    return null;
  }
}
