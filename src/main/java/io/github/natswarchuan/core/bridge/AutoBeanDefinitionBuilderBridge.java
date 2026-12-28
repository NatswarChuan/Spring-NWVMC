package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import java.lang.reflect.Method;

/**
 * Pure Java reflection helper populating Spring {@code RootBeanDefinition} metadata for
 * {@code @AutoBean} factory methods without compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-22
 */
public final class AutoBeanDefinitionBuilderBridge {

  private AutoBeanDefinitionBuilderBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Sets bean class, target type, and constructor autowire mode on a {@code RootBeanDefinition}. */
  public static void applyBeanTargetAndAutowire(
      final Object bd, final Class<?> rbdClass, final Class<?> targetBeanClass) throws Exception {
    ReflectionMetadataCacheUtil
        .resolveMethod(rbdClass, CommonConstant.STR_SET_BEAN_CLASS, Class.class)
        .invoke(bd, targetBeanClass);
    ReflectionMetadataCacheUtil
        .resolveMethod(rbdClass, CommonConstant.STR_SET_TARGET_TYPE, Class.class)
        .invoke(bd, targetBeanClass);
    ReflectionMetadataCacheUtil
        .resolveMethod(rbdClass, CommonConstant.STR_SET_AUTOWIRE_MODE, int.class)
        .invoke(bd, BridgeConstant.AUTOWIRE_CONSTRUCTOR);
  }

  /** Sets factory bean name and factory method name on a {@code RootBeanDefinition}. */
  public static void applyFactoryMethodMetadata(
      final Object bd, final String configBeanName, final Method method) throws Exception {
    final Class<?> rbdClass = bd.getClass();
    ReflectionMetadataCacheUtil
        .resolveMethod(rbdClass, CommonConstant.STR_SET_FACTORY_BEAN_NAME, String.class)
        .invoke(bd, configBeanName);
    ReflectionMetadataCacheUtil
        .resolveMethod(rbdClass, CommonConstant.STR_SET_FACTORY_METHOD_NAME, String.class)
        .invoke(bd, method.getName());
  }
}
