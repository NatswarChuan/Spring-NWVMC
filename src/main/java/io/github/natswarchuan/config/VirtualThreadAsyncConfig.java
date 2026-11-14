package io.github.natswarchuan.config;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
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
 * {@link VirtualThreadContextPropagatingTaskDecorator} to ensure trace IDs, security credentials,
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

  private final VirtualThreadContextPropagatingTaskDecorator taskDecorator;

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
      final Class<?> executorClass = Class.forName(BridgeConstant.CLASS_SIMPLE_ASYNC_TASK_EXECUTOR);
      final Object executor = executorClass.getConstructor(String.class)
          .newInstance(BridgeConstant.VIRTUAL_THREAD_PREFIX);
      executorClass.getMethod("setVirtualThreads", boolean.class).invoke(executor, true);

      final Class<?> decoratorInterface = Class.forName(BridgeConstant.CLASS_TASK_DECORATOR);
      final Object decoratorProxy = Proxy.newProxyInstance(
          decoratorInterface.getClassLoader(),
          new Class<?>[]{decoratorInterface},
          new InvocationHandler() {
            @Override
            public Object invoke(final Object proxy, final Method method, final Object[] args) throws Throwable {
              if (Objects.equals(method.getName(), "decorate")) {
                return taskDecorator.decorate((Runnable) args[0]);
              }
              return null;
            }
          }
      );
      executorClass.getMethod("setTaskDecorator", decoratorInterface).invoke(executor, decoratorProxy);
      return executor;
    } catch (final Exception ex) {
      log.debug("Reflective SimpleAsyncTaskExecutor fallback: {}", ex.getMessage());
      return new Object();
    }
  }
}
