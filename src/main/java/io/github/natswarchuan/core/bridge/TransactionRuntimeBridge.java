package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.bridge.dto.BridgeWiringContextDto;
import io.github.natswarchuan.core.bridge.handler.TransactionCallbackHandler;
import io.github.natswarchuan.core.bridge.util.TransactionManagerLookupUtil;
import io.github.natswarchuan.exception.InvalidConfigurationException;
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
    final Object txTemplate = resolveOrCreateDefaultTemplate(context);
    if (Objects.isNull(txTemplate)) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION,
          CommonConstant.STR_TRANSACTION_TEMPLATE_REFLECTION_FAIL);
    }
    return executeViaTransactionTemplate(txTemplate, callback);
  }

  /** Looks up an existing {@code transactionTemplate} bean if registered in context. */
  public static Object findExistingTemplateBean(final RuntimeContext context) {
    if (!context.containsBean(CommonConstant.STR_TRANSACTION_TEMPLATE)) {
      return null;
    }
    return context.getBean(CommonConstant.STR_TRANSACTION_TEMPLATE);
  }

  /** Resolves {@code transactionTemplate} or creates one from {@code PlatformTransactionManager}. */
  public static Object resolveOrCreateDefaultTemplate(final RuntimeContext context) {
    final Object existing = findExistingTemplateBean(context);
    if (Objects.nonNull(existing)) {
      return existing;
    }
    final Class<?> ptmClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_PLATFORM_TRANSACTION_MANAGER);
    final Class<?> tplClass =
        ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_TRANSACTION_TEMPLATE);
    if (Objects.isNull(ptmClass)) {
      return null;
    }
    if (Objects.isNull(tplClass)) {
      return null;
    }
    final Object txManager =
        TransactionManagerLookupUtil.resolvePrimaryTransactionManager(context, ptmClass);
    if (Objects.isNull(txManager)) {
      return null;
    }
    try {
      final Constructor<?> ctor = ReflectionMetadataCacheUtil.resolveConstructor(tplClass, ptmClass);
      if (Objects.isNull(ctor)) {
        return null;
      }
      return ctor.newInstance(txManager);
    } catch (final Exception ex) {
      log.debug(
          CommonConstant.STR_TRANSACTION_TEMPLATE_REFLECTION_FAIL,
          SpringRuntimeBridge.extractThrowableMessage(ex));
      return null;
    }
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
    if (Objects.isNull(context)) {
      return callback.doInTransaction();
    }
    final Object requiresNewTemplate = createRequiresNewTemplate(context);
    if (Objects.isNull(requiresNewTemplate)) {
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION,
          CommonConstant.STR_TRANSACTION_TEMPLATE_REFLECTION_FAIL);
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
    final Object txManager =
        TransactionManagerLookupUtil.resolvePrimaryTransactionManager(context, platformTxMgrClass);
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
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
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
    return invokeTemplateWithProxy(
        BridgeWiringContextDto.builder()
            .target(txTemplate)
            .method(executeMethod)
            .primaryClass(callbackInterface)
            .callback(callback)
            .build());
  }

  /**
   * Creates a dynamic {@code TransactionCallback} proxy and executes it against the host template.
   *
   * @param <T> result type
   * @param ctx wiring descriptor carrying template, executeMethod, callbackInterface, and callback
   * @return transaction execution result
   * @throws Throwable when underlying execution fails
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> T invokeTemplateWithProxy(final BridgeWiringContextDto ctx) throws Throwable {
    final Class<?> callbackInterface = ctx.getPrimaryClass();
    try {
      final Object callbackProxy = Proxy.newProxyInstance(
          callbackInterface.getClassLoader(),
          new Class<?>[] {callbackInterface},
          new TransactionCallbackHandler<>((TransactionCallback<T>) ctx.getCallback())
      );
      return (T) ctx.getMethod().invoke(ctx.getTarget(), callbackProxy);
    } catch (final InvocationTargetException invocationEx) {
      if (Objects.nonNull(invocationEx.getTargetException())) {
        throw invocationEx.getTargetException();
      }
      throw invocationEx;
    } catch (final io.github.natswarchuan.exception.BaseBusinessException businessEx) {
      throw businessEx;
    } catch (final Exception ex) {
      log.error(
          CommonConstant.STR_TRANSACTION_TEMPLATE_REFLECTION_FAIL,
          SpringRuntimeBridge.extractThrowableMessage(ex)
      );
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION,
          CommonConstant.STR_TRANSACTION_TEMPLATE_REFLECTION_FAIL);
    }
  }

  /** Executes a task immediately after the active transaction commits, or inline if inactive. */
  public static void executeAfterCommit(final Runnable task) {
    TransactionSynchronizationBridge.executeAfterCommit(task);
  }

  /** Attempts to register a reflective {@code TransactionSynchronization} when active. */
  public static boolean tryRegisterAfterCommitSynchronization(final Runnable task) {
    return TransactionSynchronizationBridge.tryRegisterAfterCommitSynchronization(task);
  }

  /** Registers the {@code TransactionSynchronization} dynamic proxy on the active manager. */
  public static boolean registerSynchronizationProxy(
      final Class<?> syncManagerClass, final Runnable task) throws Exception {
    return TransactionSynchronizationBridge.registerSynchronizationProxy(syncManagerClass, task);
  }
}
