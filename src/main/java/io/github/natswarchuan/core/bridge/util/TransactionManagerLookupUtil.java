package io.github.natswarchuan.core.bridge.util;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import java.util.Objects;

/**
 * Pure Java lookup helper resolving the primary Spring {@code PlatformTransactionManager} bean
 * (preferring the standard {@code transactionManager} name before type lookup).
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
public final class TransactionManagerLookupUtil {

  private TransactionManagerLookupUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Resolves {@code @Primary} / named {@code transactionManager} bean safely when present. */
  public static Object resolvePrimaryTransactionManager(
      final RuntimeContext context, final Class<?> platformTxMgrClass) {
    if (Objects.isNull(context)) {
      return null;
    }
    if (Objects.isNull(platformTxMgrClass)) {
      return null;
    }
    if (context.containsBean(BridgeConstant.STR_TRANSACTION_MANAGER)) {
      final Object named = context.getBean(BridgeConstant.STR_TRANSACTION_MANAGER);
      if (platformTxMgrClass.isInstance(named)) {
        return named;
      }
    }
    return context.getBean(platformTxMgrClass);
  }

  /** Returns {@code true} when a host transaction is currently active on this thread. */
  public static boolean isTransactionActive() {
    try {
      final Class<?> syncClass =
          io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil.resolveClass(
              BridgeConstant.CLASS_TRANSACTION_SYNCHRONIZATION_MANAGER);
      if (Objects.isNull(syncClass)) {
        return false;
      }
      final java.lang.reflect.Method activeMethod =
          io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil.resolveMethod(
              syncClass, BridgeConstant.METHOD_IS_ACTUAL_TRANSACTION_ACTIVE);
      if (Objects.isNull(activeMethod)) {
        return false;
      }
      return Boolean.TRUE.equals(activeMethod.invoke(null));
    } catch (final Exception ex) {
      return false;
    }
  }
}
