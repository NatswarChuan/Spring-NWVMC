package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.bridge.handler.TransactionCallbackHandler;
import io.github.natswarchuan.core.bridge.handler.TransactionSynchronizationHandler;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Universal dynamic transaction bridge decoupling framework services from Spring Transaction.
 *
 * <p>Executes operations within Spring's {@code PlatformTransactionManager} or
 * {@code TransactionTemplate} reflectively when present, or executes directly in standalone runtimes.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
public final class TransactionRuntimeBridge {

  private TransactionRuntimeBridge() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Executes a transactional callback through Spring transaction infrastructure if present.
   *
   * @param <T> result type
   * @param context framework runtime context
   * @param callback transactional callback
   * @return computation result
   * @throws Throwable when execution raises an error
   */
  public static <T> T executeInTransaction(
      final RuntimeContext context,
      final TransactionCallback<T> callback
  ) throws Throwable {
    Objects.requireNonNull(callback, CommonConstant.STR_TRANSACTION_CALLBACK_CANNOT_BE_NULL);
    if (Objects.isNull(context)) {
      return callback.doInTransaction();
    }
    if (!context.containsBean(CommonConstant.STR_TRANSACTION_TEMPLATE)) {
      return callback.doInTransaction();
    }
    final Object txTemplate = context.getBean(CommonConstant.STR_TRANSACTION_TEMPLATE);
    if (Objects.isNull(txTemplate)) {
      return callback.doInTransaction();
    }
    return executeViaTransactionTemplate(txTemplate, callback);
  }

  /**
   * Executes a callback inside an isolated {@code PROPAGATION_REQUIRES_NEW} transaction boundary
   * without requiring CGLIB proxying on {@code final class} helper beans.
   *
   * @param <T> result type
   * @param context framework runtime context
   * @param callback transactional callback
   * @return computation result
   * @throws Throwable when execution raises an error
   */
  public static <T> T executeInNewTransaction(
      final RuntimeContext context,
      final TransactionCallback<T> callback
  ) throws Throwable {
    Objects.requireNonNull(callback, CommonConstant.STR_TRANSACTION_CALLBACK_CANNOT_BE_NULL);
    final Object requiresNewTemplate = createRequiresNewTemplate(context);
    if (Objects.isNull(requiresNewTemplate)) {
      return callback.doInTransaction();
    }
    return executeViaTransactionTemplate(requiresNewTemplate, callback);
  }

  /**
   * Builds a dedicated host {@code TransactionTemplate} configured with
   * {@code PROPAGATION_REQUIRES_NEW} using cached reflection metadata.
   *
   * @param context framework runtime context
   * @return configured host transaction template or {@code null} in standalone environments
   */
  public static Object createRequiresNewTemplate(final RuntimeContext context) {
    if (Objects.isNull(context)) {
      return null;
    }
    final Class<?> platformTxMgrClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_PLATFORM_TRANSACTION_MANAGER);
    if (Objects.isNull(platformTxMgrClass)) {
      return null;
    }
    final Object txManager = context.getBean(platformTxMgrClass);
    if (Objects.isNull(txManager)) {
      return null;
    }
    final Class<?> txTemplateClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_TRANSACTION_TEMPLATE);
    if (Objects.isNull(txTemplateClass)) {
      return null;
    }
    return instantiateRequiresNewTemplate(txTemplateClass, platformTxMgrClass, txManager);
  }

  /**
   * Instantiates a fresh transaction template and configures {@code PROPAGATION_REQUIRES_NEW}.
   *
   * @param txTemplateClass host transaction template class
   * @param platformTxMgrClass host platform transaction manager class
   * @param txManager resolved transaction manager instance
   * @return configured transaction template or {@code null} if instantiation fails
   */
  public static Object instantiateRequiresNewTemplate(
      final Class<?> txTemplateClass,
      final Class<?> platformTxMgrClass,
      final Object txManager
  ) {
    try {
      final Constructor<?> constructor =
          ReflectionMetadataCacheUtil.resolveConstructor(txTemplateClass, platformTxMgrClass);
      if (Objects.isNull(constructor)) {
        return null;
      }
      final Object txTemplate = constructor.newInstance(txManager);
      final Method setPropagationMethod = ReflectionMetadataCacheUtil.resolveMethod(
          txTemplateClass,
          BridgeConstant.METHOD_SET_PROPAGATION_BEHAVIOR,
          int.class
      );
      if (Objects.nonNull(setPropagationMethod)) {
        setPropagationMethod.invoke(txTemplate, BridgeConstant.PROPAGATION_REQUIRES_NEW);
      }
      return txTemplate;
    } catch (final Exception ex) {
      log.debug(
          CommonConstant.STR_TRANSACTION_TEMPLATE_REFLECTION_FAIL,
          SpringRuntimeBridge.extractThrowableMessage(ex)
      );
      return null;
    }
  }

  /**
   * Reflectively invokes {@code TransactionTemplate.execute(TransactionCallback)}.
   *
   * @param <T> result type
   * @param txTemplate Spring TransactionTemplate instance
   * @param callback business callback
   * @return execution result
   * @throws Throwable when callback or transaction execution raises an error
   */
  @SuppressWarnings("unchecked")
  public static <T> T executeViaTransactionTemplate(
      final Object txTemplate,
      final TransactionCallback<T> callback
  ) throws Throwable {
    final Class<?> callbackInterface =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_TRANSACTION_CALLBACK);
    if (Objects.isNull(callbackInterface)) {
      return callback.doInTransaction();
    }
    final Method executeMethod = ReflectionMetadataCacheUtil.resolveMethod(
        txTemplate.getClass(),
        BridgeConstant.METHOD_EXECUTE,
        callbackInterface
    );
    if (Objects.isNull(executeMethod)) {
      return callback.doInTransaction();
    }
    return invokeTemplateWithProxy(txTemplate, executeMethod, callbackInterface, callback);
  }

  /**
   * Creates a dynamic {@code TransactionCallback} proxy and executes it against the host template.
   *
   * @param <T> result type
   * @param txTemplate host transaction template
   * @param executeMethod resolved {@code execute} method handle
   * @param callbackInterface host {@code TransactionCallback} interface class
   * @param callback framework transactional callback
   * @return transaction execution result
   * @throws Throwable when underlying execution fails
   */
  @SuppressWarnings("unchecked")
  public static <T> T invokeTemplateWithProxy(
      final Object txTemplate,
      final Method executeMethod,
      final Class<?> callbackInterface,
      final TransactionCallback<T> callback
  ) throws Throwable {
    try {
      final Object callbackProxy = Proxy.newProxyInstance(
          callbackInterface.getClassLoader(),
          new Class<?>[] {callbackInterface},
          new TransactionCallbackHandler<>(callback)
      );
      return (T) executeMethod.invoke(txTemplate, callbackProxy);
    } catch (final InvocationTargetException invocationEx) {
      if (Objects.nonNull(invocationEx.getTargetException())) {
        throw invocationEx.getTargetException();
      }
      throw invocationEx;
    } catch (final Exception ex) {
      log.debug(
          CommonConstant.STR_TRANSACTION_TEMPLATE_REFLECTION_FAIL,
          SpringRuntimeBridge.extractThrowableMessage(ex)
      );
      return callback.doInTransaction();
    }
  }

  /**
   * Schedules a task to execute immediately after the current transaction successfully commits.
   * If no transaction is active or Spring Transaction is unavailable, executes immediately.
   *
   * @param task runnable task to execute
   */
  public static void executeAfterCommit(final Runnable task) {
    if (Objects.isNull(task)) {
      return;
    }
    if (!tryRegisterAfterCommitSynchronization(task)) {
      task.run();
    }
  }

  /**
   * Attempts to register a cached reflective {@code TransactionSynchronization} when a host
   * transaction is currently active.
   *
   * @param task runnable callback to run after commit
   * @return {@code true} when registered for deferred post-commit execution; {@code false} otherwise
   */
  public static boolean tryRegisterAfterCommitSynchronization(final Runnable task) {
    try {
      final Class<?> syncManagerClass = ReflectionMetadataCacheUtil.resolveClass(
          BridgeConstant.CLASS_TRANSACTION_SYNCHRONIZATION_MANAGER);
      if (Objects.isNull(syncManagerClass)) {
        return false;
      }
      final Method isSyncActiveMethod = ReflectionMetadataCacheUtil.resolveMethod(
          syncManagerClass, CommonConstant.STR_IS_SYNCHRONIZATION_ACTIVE);
      if (Objects.isNull(isSyncActiveMethod)) {
        return false;
      }
      if (!Boolean.TRUE.equals(isSyncActiveMethod.invoke(null))) {
        return false;
      }
      return registerSynchronizationProxy(syncManagerClass, task);
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_TRANSACTION_SYNCHRONIZATION_SKIPPED,
          SpringRuntimeBridge.extractThrowableMessage(ex));
      return false;
    }
  }

  /**
   * Creates and registers the {@code TransactionSynchronization} dynamic proxy on the active
   * transaction synchronization manager.
   *
   * @param syncManagerClass host {@code TransactionSynchronizationManager} class
   * @param task post-commit task
   * @return {@code true} when registration succeeded
   * @throws Exception when reflective registration fails
   */
  public static boolean registerSynchronizationProxy(
      final Class<?> syncManagerClass, final Runnable task) throws Exception {
    final Class<?> syncClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_TRANSACTION_SYNCHRONIZATION);
    if (Objects.isNull(syncClass)) {
      return false;
    }
    final Method regMethod = ReflectionMetadataCacheUtil.resolveMethod(
        syncManagerClass, CommonConstant.STR_REGISTER_SYNCHRONIZATION, syncClass);
    if (Objects.isNull(regMethod)) {
      return false;
    }
    final Object syncProxy = Proxy.newProxyInstance(
        syncClass.getClassLoader(),
        new Class<?>[] {syncClass},
        new TransactionSynchronizationHandler(task));
    regMethod.invoke(null, syncProxy);
    return true;
  }
}
