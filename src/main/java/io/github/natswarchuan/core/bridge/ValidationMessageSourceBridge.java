package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.HostMessageSourceLookupUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge creating a Spring {@code LocalValidatorFactoryBean} wired to the
 * host {@code MessageSource} so Bean Validation interpolates localized keys without introducing
 * compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
@Slf4j
public final class ValidationMessageSourceBridge {

  private ValidationMessageSourceBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Builds and initializes a {@code LocalValidatorFactoryBean} bound to the host {@code
   * MessageSource}, or returns {@code null} when unavailable.
   *
   * @param runtimeContext framework runtime context adapter (nullable)
   * @return initialized validator bean instance, or {@code null}
   */
  public static Object createLocalizedValidatorIfAvailable(final RuntimeContext runtimeContext) {
    final Object messageSource =
        HostMessageSourceLookupUtil.findHostMessageSourceBean(runtimeContext);
    if (Objects.isNull(messageSource)) {
      return null;
    }
    try {
      final Class<?> factoryClass =
          ReflectionMetadataCacheUtil.resolveClass(
              BridgeConstant.CLASS_LOCAL_VALIDATOR_FACTORY_BEAN);
      final Class<?> msgSourceClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_MESSAGE_SOURCE);
      if (Objects.isNull(factoryClass)) {
        return null;
      }
      if (Objects.isNull(msgSourceClass)) {
        return null;
      }
      final Object factoryBean =
          ReflectionMetadataCacheUtil.resolveConstructor(factoryClass).newInstance();
      final Method setMsgSource =
          ReflectionMetadataCacheUtil.resolveMethod(
              factoryClass, BridgeConstant.METHOD_SET_VALIDATION_MESSAGE_SOURCE, msgSourceClass);
      if (Objects.nonNull(setMsgSource)) {
        setMsgSource.invoke(factoryBean, messageSource);
      }
      final Method afterProps =
          ReflectionMetadataCacheUtil.resolveMethod(
              factoryClass, BridgeConstant.METHOD_AFTER_PROPERTIES_SET);
      if (Objects.nonNull(afterProps)) {
        afterProps.invoke(factoryBean);
      }
      return factoryBean;
    } catch (final Exception ex) {
      log.debug(BridgeConstant.LOG_VALIDATOR_BRIDGE_SKIPPED, ex.getMessage(), ex);
      return null;
    }
  }
}
