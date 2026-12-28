package io.github.natswarchuan.config;



import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.SecurityConstant;
import io.github.natswarchuan.common.helper.VirtualThreadTaskDecoratorHelper;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.proxy.util.ControllerProxyObjectUtil;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.exception.InvalidConfigurationException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise Java 21 Virtual Thread configuration establishing high-throughput asynchronous execution.
 *
 * <p>Equips background pipelines with lightweight virtual threads coupled with
 * {@link VirtualThreadTaskDecoratorHelper} to ensure trace IDs, security credentials,
 * and tenant identifiers are seamlessly preserved with zero compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoConfigurationBean
@RequiredArgsConstructor
public class VirtualThreadAsyncConfig {

  private final VirtualThreadTaskDecoratorHelper taskDecorator;

  /**
   * Primary asynchronous task executor backed by Java 21 Virtual Threads.
   *
   * @return virtual thread task executor bean
   */
  @AutoBean(
      value = {
          BridgeConstant.BEAN_APPLICATION_TASK_EXECUTOR,
          BridgeConstant.BEAN_VIRTUAL_THREAD_TASK_EXECUTOR
      },
      targetTypeName = BridgeConstant.CLASS_ASYNC_TASK_EXECUTOR,
      primary = true
  )
  public Object applicationTaskExecutor() {
    try {
      final Class<?> executorClass =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_SIMPLE_ASYNC_TASK_EXECUTOR);
      final Object executor =
          ReflectionMetadataCacheUtil.resolveConstructor(executorClass, String.class)
              .newInstance(BridgeConstant.VIRTUAL_THREAD_PREFIX);
      ReflectionMetadataCacheUtil.resolveMethod(
              executorClass, CommonConstant.STR_SET_VIRTUAL_THREADS, boolean.class)
          .invoke(executor, true);
      final Method terminationSetter =
          ReflectionMetadataCacheUtil.resolveMethod(
              executorClass,
              io.github.natswarchuan.common.constant.BatchCopyConstant.METHOD_SET_TASK_TERMINATION_TIMEOUT,
              long.class);
      if (Objects.nonNull(terminationSetter)) {
        terminationSetter.invoke(
            executor,
            io.github.natswarchuan.common.constant.BatchCopyConstant.VIRTUAL_THREAD_TERMINATION_TIMEOUT_MILLIS);
      }

      final Class<?> decoratorInterface =
          ReflectionMetadataCacheUtil.resolveClass(BridgeConstant.CLASS_TASK_DECORATOR);
      final Object decoratorProxy = Proxy.newProxyInstance(
          decoratorInterface.getClassLoader(),
          new Class<?>[]{decoratorInterface},
          this::invokeTaskDecoratorProxy
      );
      ReflectionMetadataCacheUtil.resolveMethod(
              executorClass, CommonConstant.STR_SET_TASK_DECORATOR, decoratorInterface)
          .invoke(executor, decoratorProxy);
      return executor;
    } catch (final Exception ex) {
      log.error(CommonConstant.STR_REFLECTIVE_SIMPLE_ASYNC_TASK_EXECUTO, ex.getMessage(), ex);
      throw new InvalidConfigurationException(
          SecurityConstant.ERR_INVALID_CONFIGURATION, ex.getMessage());
    }
  }

  /**
   * Handles method invocations on the dynamic TaskDecorator proxy.
   *
   * @param proxy dynamic proxy instance
   * @param method invoked method
   * @param args invocation arguments
   * @return decorated Runnable or null
   */
  public Object invokeTaskDecoratorProxy(
      final Object proxy,
      final Method method,
      final Object[] args) {
    if (Objects.isNull(method)) {
      return null;
    }
    final String methodName = method.getName();
    if (Objects.equals(methodName, CommonConstant.METHOD_EQUALS)) {
      return ControllerProxyObjectUtil.invokeProxyEquals(proxy, args);
    }
    if (ControllerProxyObjectUtil.isObjectStandardMethod(methodName)) {
      return ControllerProxyObjectUtil.invokeStandardDescriptorMethod(
          proxy, CommonConstant.STR_DECORATE, methodName);
    }
    if (!Objects.equals(methodName, CommonConstant.STR_DECORATE)) {
      return null;
    }
    if (Objects.isNull(args)) {
      return null;
    }
    if (args.length < CommonConstant.ONE) {
      return null;
    }
    return taskDecorator.decorate((Runnable) args[CommonConstant.ZERO]);
  }
}
