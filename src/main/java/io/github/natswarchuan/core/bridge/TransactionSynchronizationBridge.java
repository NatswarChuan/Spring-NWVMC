package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.bridge.handler.TransactionSynchronizationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bridge registering post-commit {@code TransactionSynchronization} callbacks
 * without compile-time Spring Transaction imports.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@Slf4j
public final class TransactionSynchronizationBridge {

  private TransactionSynchronizationBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Executes a task immediately after the active transaction commits, or inline if inactive. */
  public static void executeAfterCommit(final Runnable task) {
    if (Objects.isNull(task)) {
      return;
    }
    if (!tryRegisterAfterCommitSynchronization(task)) {
      task.run();
    }
  }

  /** Returns {@code true} when Spring transaction synchronization is active on the current thread. */
  public static boolean isActualTransactionActive() {
    try {
      final Class<?> syncManagerClass =
          ReflectionMetadataCacheUtil.resolveClass(
              BridgeConstant.CLASS_TRANSACTION_SYNCHRONIZATION_MANAGER);
      if (Objects.isNull(syncManagerClass)) {
        return false;
      }
      final Method isSyncActiveMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              syncManagerClass, CommonConstant.STR_IS_SYNCHRONIZATION_ACTIVE);
      if (Objects.isNull(isSyncActiveMethod)) {
        return false;
      }
      return Boolean.TRUE.equals(isSyncActiveMethod.invoke(null));
    } catch (final Exception ex) {
      return false;
    }
  }

  /** Attempts to register a reflective {@code TransactionSynchronization} when active. */
  public static boolean tryRegisterAfterCommitSynchronization(final Runnable task) {
    try {
      final Class<?> syncManagerClass =
          ReflectionMetadataCacheUtil.resolveClass(
              BridgeConstant.CLASS_TRANSACTION_SYNCHRONIZATION_MANAGER);
      if (Objects.isNull(syncManagerClass)) {
        return false;
      }
      final Method isSyncActiveMethod =
          ReflectionMetadataCacheUtil.resolveMethod(
              syncManagerClass, CommonConstant.STR_IS_SYNCHRONIZATION_ACTIVE);
      if (Objects.isNull(isSyncActiveMethod)) {
        return false;
      }
      if (!Boolean.TRUE.equals(isSyncActiveMethod.invoke(null))) {
        return false;
      }
      return registerSynchronizationProxy(syncManagerClass, task);
    } catch (final Exception ex) {
      log.debug(
          CommonConstant.STR_TRANSACTION_SYNCHRONIZATION_SKIPPED,
          SpringRuntimeBridge.extractThrowableMessage(ex));
      return false;
    }
  }

  /** Registers the {@code TransactionSynchronization} dynamic proxy on the active manager. */
  public static boolean registerSynchronizationProxy(
      final Class<?> syncManagerClass, final Runnable task) throws Exception {
    final Class<?> syncClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_TRANSACTION_SYNCHRONIZATION);
    if (Objects.isNull(syncClass)) {
      return false;
    }
    final Method regMethod =
        ReflectionMetadataCacheUtil.resolveMethod(
            syncManagerClass, CommonConstant.STR_REGISTER_SYNCHRONIZATION, syncClass);
    if (Objects.isNull(regMethod)) {
      return false;
    }
    final Object syncProxy =
        Proxy.newProxyInstance(
            syncClass.getClassLoader(),
            new Class<?>[] {syncClass},
            new TransactionSynchronizationHandler(task));
    regMethod.invoke(null, syncProxy);
    return true;
  }
}
