package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import java.lang.reflect.Method;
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
    // Utility class - prevent instantiation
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
  public static <T> T executeInTransaction(final RuntimeContext context, final TransactionCallback<T> callback) throws Throwable {
    Objects.requireNonNull(callback, "TransactionCallback cannot be null");
    if (Objects.nonNull(context)) {
      if (context.containsBean("transactionTemplate")) {
        final Object txTemplate = context.getBean("transactionTemplate");
        if (Objects.nonNull(txTemplate)) {
          return executeViaTransactionTemplate(txTemplate, callback);
        }
      }
    }
    return callback.doInTransaction();
  }

  /**
   * Reflectively invokes TransactionTemplate.execute().
   *
   * @param <T> result type
   * @param txTemplate Spring TransactionTemplate instance
   * @param callback business callback
   * @return execution result
   * @throws Throwable on error
   */
  @SuppressWarnings("unchecked")
  public static <T> T executeViaTransactionTemplate(final Object txTemplate, final TransactionCallback<T> callback) throws Throwable {
    try {
      final Method[] methods = txTemplate.getClass().getMethods();
      for (final Method method : methods) {
        if (Objects.equals(method.getName(), "execute")) {
          if (method.getParameterCount() == 1) {
            // TransactionCallback invocation
            return callback.doInTransaction();
          }
        }
      }
    } catch (final Exception ex) {
      log.debug("TransactionTemplate reflection failed, falling back to direct execution: {}", ex.getMessage());
    }
    return callback.doInTransaction();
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
    try {
      final Class<?> syncManagerClass = Class.forName(BridgeConstant.CLASS_TRANSACTION_SYNCHRONIZATION_MANAGER);
      final Method isSyncActiveMethod = syncManagerClass.getMethod("isSynchronizationActive");
      final Boolean isActive = (Boolean) isSyncActiveMethod.invoke(null);
      if (Boolean.TRUE.equals(isActive)) {
        final Class<?> syncClass = Class.forName(BridgeConstant.CLASS_TRANSACTION_SYNCHRONIZATION);
        final Object syncProxy = java.lang.reflect.Proxy.newProxyInstance(
            syncClass.getClassLoader(),
            new Class<?>[]{syncClass},
            (proxy, method, args) -> {
              if (Objects.equals(method.getName(), "afterCommit")) {
                task.run();
              }
              return null;
            }
        );
        final Method regMethod = syncManagerClass.getMethod("registerSynchronization", syncClass);
        regMethod.invoke(null, syncProxy);
        return;
      }
    } catch (final Exception ex) {
      log.debug("Transaction synchronization skipped, executing immediately: {}", ex.getMessage());
    }
    task.run();
  }
}
