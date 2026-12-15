package io.github.natswarchuan.core.proxy.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.constant.ReflectionCacheConstant;
import io.github.natswarchuan.core.proxy.dto.ProxyThreadLocalSnapshotDto;
import io.github.natswarchuan.module.datasource.context.DataSourceContextHolder;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java stateless utility capturing and restoring proxy dispatch ThreadLocal state so nested
 * proxy/escape-hatch invocations restore prior ThreadLocal bindings rather than wiping them.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Slf4j
public final class ProxyThreadLocalContextUtil {

  private ProxyThreadLocalContextUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Captures current proxy ThreadLocals into an immutable snapshot, then binds active dispatch
   * metadata on this thread.
   *
   * @param controllerInterface controller proxy interface
   * @param method invoked proxy method descriptor
   * @param args invocation arguments
   * @param <A> invocation argument array element type
   * @return immutable snapshot DTO for {@code finally} restoration
   */
  public static <A> ProxyThreadLocalSnapshotDto bindAndCapturePrevious(
      final Class<?> controllerInterface, final Method method, final A[] args) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_BIND_PROXY_THREAD_LOCALS);
    final ProxyThreadLocalSnapshotDto snapshot =
        ProxyThreadLocalSnapshotDto.builder()
            .previousControllerInterface(ReflectionCacheConstant.ACTIVE_CONTROLLER_INTERFACE.get())
            .previousInvokedMethod(ReflectionCacheConstant.ACTIVE_INVOKED_METHOD.get())
            .previousInvocationArgs(ReflectionCacheConstant.ACTIVE_INVOCATION_ARGS.get())
            .previousDataSourceKey(DataSourceContextHolder.peekDataSourceKey())
            .build();
    ControllerDtoContractUtil.bindControllerInterface(controllerInterface);
    ControllerDtoContractUtil.bindInvokedMethod(method);
    ControllerProxyObjectUtil.bindInvocationArgs(args);
    log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_BIND_PROXY_THREAD_LOCALS);
    return snapshot;
  }

  /**
   * Restores all 4 proxy ThreadLocal bindings exactly to their captured pre-invocation states.
   *
   * @param snapshot snapshot captured prior to dispatch (may be {@code null})
   */
  public static void restorePrevious(final ProxyThreadLocalSnapshotDto snapshot) {
    log.debug(LogConstant.START_METHOD, LogConstant.OP_RESTORE_PROXY_THREAD_LOCALS);
    try {
      if (Objects.isNull(snapshot)) {
        return;
      }
      ControllerDtoContractUtil.bindControllerInterface(snapshot.getPreviousControllerInterface());
      ControllerDtoContractUtil.bindInvokedMethod(snapshot.getPreviousInvokedMethod());
      ControllerProxyObjectUtil.bindInvocationArgs(snapshot.getPreviousInvocationArgs());
      if (Objects.isNull(snapshot.getPreviousControllerInterface())) {
        ReflectionCacheConstant.ACTIVE_CONTROLLER_INTERFACE.remove();
      }
      if (Objects.isNull(snapshot.getPreviousInvokedMethod())) {
        ReflectionCacheConstant.ACTIVE_INVOKED_METHOD.remove();
      }
      if (Objects.isNull(snapshot.getPreviousInvocationArgs())) {
        ReflectionCacheConstant.ACTIVE_INVOCATION_ARGS.remove();
      }
      ControllerProxyOutcomeUtil.restoreDataSourceContext(snapshot.getPreviousDataSourceKey());
    } finally {
      log.debug(LogConstant.FINISH_METHOD, LogConstant.OP_RESTORE_PROXY_THREAD_LOCALS);
    }
  }
}
