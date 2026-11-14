package io.github.natswarchuan.core.bridge;

import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.OpenApiDynamicPathsHelper;
import io.github.natswarchuan.core.proxy.AutoControllerScannerConfig;
import io.github.natswarchuan.module.event.BaseEntityEvent;
import io.github.natswarchuan.module.event.EntityCreatedEvent;
import io.github.natswarchuan.module.event.EntityDeletedEvent;
import io.github.natswarchuan.module.event.EntityStateChangedEvent;
import io.github.natswarchuan.module.event.EntityUpdatedEvent;
import io.github.natswarchuan.module.event.outbox.TransactionalOutboxHelper;
import io.github.natswarchuan.module.realtime.EntityEventSseBroadcasterListener;
import io.github.natswarchuan.module.realtime.websocket.listener.EntityEventWebSocketBroadcasterListener;
import io.github.natswarchuan.module.webhook.listener.EntityEventWebhookDispatcherListener;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure Java reflection bootstrap bridge orchestrating lifecycle registration, WebMVC wiring,
 * and domain event routing without compile-time Spring imports.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-08
 */
@Slf4j
public final class PureJavaSpringBootstrapBridge {

  private static final Set<Integer> INITIALIZED_CONTEXTS = ConcurrentHashMap.newKeySet();

  private PureJavaSpringBootstrapBridge() {
    // Utility bridge class - prevent instantiation
  }

  /**
   * Bootstraps all pure Java framework components into the host runtime context.
   *
   * @param hostEventListenerProcessor injected internal event listener processor bean
   */
  public static void bootstrap(final Object hostEventListenerProcessor) {
    if (Objects.isNull(hostEventListenerProcessor)) {
      return;
    }
    final Object applicationContext = extractApplicationContext(hostEventListenerProcessor);
    if (Objects.isNull(applicationContext)) {
      return;
    }
    final Object beanFactory = extractBeanFactory(applicationContext);
    if (Objects.isNull(beanFactory)) {
      return;
    }

    PureJavaBeanRegistrarBridgeHelper.registerEntityScanPackages(beanFactory);
    PureJavaBeanRegistrarBridgeHelper.bindAndRegisterProperties(applicationContext, beanFactory);
    PureJavaBeanRegistrarBridgeHelper.registerCoreRuntimeSingletons(applicationContext, beanFactory);
    PureJavaBeanRegistrarBridgeHelper.scanAndRegisterAllFrameworkComponents(beanFactory);
    registerContextApplicationListener(applicationContext);
  }

  /**
   * Extracts the ConfigurableApplicationContext field from the host EventListenerMethodProcessor.
   *
   * @param processor host event listener processor instance
   * @return ApplicationContext instance or null
   */
  public static Object extractApplicationContext(final Object processor) {
    try {
      final Field ctxField = PureJavaBeanRegistrarBridgeHelper.findFieldInHierarchy(
          processor.getClass(),
          "applicationContext"
      );
      if (Objects.nonNull(ctxField)) {
        ctxField.setAccessible(true);
        return ctxField.get(processor);
      }
    } catch (final Exception ex) {
      log.debug("Failed to extract applicationContext from processor: {}", ex.getMessage());
    }
    return null;
  }

  /**
   * Extracts the underlying BeanFactory from the host ConfigurableApplicationContext.
   *
   * @param applicationContext host ApplicationContext
   * @return BeanFactory instance or null
   */
  public static Object extractBeanFactory(final Object applicationContext) {
    try {
      return applicationContext.getClass().getMethod("getBeanFactory").invoke(applicationContext);
    } catch (final Exception ex) {
      return applicationContext;
    }
  }

  /**
   * Registers a dynamic ApplicationListener proxy on the host ConfigurableApplicationContext.
   *
   * @param applicationContext host ApplicationContext
   */
  public static void registerContextApplicationListener(final Object applicationContext) {
    try {
      final Class<?> listenerInterface = Class.forName(BridgeConstant.CLASS_APPLICATION_LISTENER);
      final Object listenerProxy = Proxy.newProxyInstance(
          listenerInterface.getClassLoader(),
          new Class<?>[]{listenerInterface},
          new InvocationHandler() {
            @Override
            public Object invoke(final Object proxy, final Method method, final Object[] args) {
              return invokeListenerMethod(applicationContext, proxy, method, args);
            }
          }
      );
      applicationContext.getClass()
          .getMethod("addApplicationListener", listenerInterface)
          .invoke(applicationContext, listenerProxy);
    } catch (final Exception ex) {
      log.warn("Failed to register dynamic ApplicationListener: {}", ex.getMessage());
    }
  }

  /**
   * Dispatches method invocations on the dynamic ApplicationListener proxy.
   *
   * @param applicationContext host ApplicationContext
   * @param proxy dynamic proxy instance
   * @param method invoked method
   * @param args method arguments
   * @return invocation result
   */
  public static Object invokeListenerMethod(
      final Object applicationContext,
      final Object proxy,
      final Method method,
      final Object[] args) {
    final String methodName = method.getName();
    if (Objects.equals(methodName, "onApplicationEvent")) {
      handleApplicationEvent(applicationContext, args[CommonConstant.ZERO]);
      return null;
    }
    if (Objects.equals(methodName, "supportsAsyncExecution")) {
      return Boolean.TRUE;
    }
    if (Objects.equals(methodName, "hashCode")) {
      return System.identityHashCode(proxy);
    }
    if (Objects.equals(methodName, "equals")) {
      return Objects.equals(System.identityHashCode(proxy), System.identityHashCode(args[CommonConstant.ZERO]));
    }
    return null;
  }

  /**
   * Dispatches host application events to context initialization or domain event listeners.
   *
   * @param applicationContext host ApplicationContext
   * @param event application event instance
   */
  public static void handleApplicationEvent(final Object applicationContext, final Object event) {
    if (Objects.isNull(event)) {
      return;
    }
    final String eventClassName = event.getClass().getName();
    if (Objects.equals(eventClassName, BridgeConstant.CLASS_CONTEXT_REFRESHED_EVENT)) {
      onContextRefreshed(applicationContext, event);
      return;
    }
    if (Objects.equals(eventClassName, BridgeConstant.CLASS_APPLICATION_READY_EVENT)) {
      onContextRefreshed(applicationContext, event);
      return;
    }
    if (eventClassName.endsWith("PayloadApplicationEvent")) {
      dispatchPayloadDomainEvent(applicationContext, event);
    }
  }

  /**
   * Executes one-time WebMVC resolver registration, exception handler wiring, and controller discovery
   * when the host ApplicationContext finishes refreshing.
   *
   * @param applicationContext host ApplicationContext
   * @param event context event
   */
  public static void onContextRefreshed(final Object applicationContext, final Object event) {
    final int contextId = System.identityHashCode(applicationContext);
    if (!INITIALIZED_CONTEXTS.add(contextId)) {
      return;
    }
    PureJavaSecurityFilterBridgeHelper.wireSecurityFilterChainProxy(applicationContext);
    PureJavaWebMvcBootstrapBridgeHelper.wireWebMvcAdapterResolversAndHandlers(applicationContext);
    PureJavaWebMvcBootstrapBridgeHelper.wireGlobalExceptionHandlerResolver(applicationContext);
    PureJavaWebMvcBootstrapBridgeHelper.registerAllConcreteFrameworkControllers(applicationContext);
    try {
      final AutoControllerScannerConfig scanner = SpringRuntimeBridge.getBean(
          applicationContext,
          AutoControllerScannerConfig.class
      );
      if (Objects.nonNull(scanner)) {
        scanner.scanAndRegisterAllProxyControllers(event);
      }
      OpenApiDynamicPathsHelper.synchronizeOpenApiBeanInContext(applicationContext);
    } catch (final Exception ex) {
      log.error("Failed to scan and register dynamic controller proxies: {}", ex.getMessage(), ex);
    }
  }

  /**
   * Extracts payload from a PayloadApplicationEvent and routes BaseEntityEvent instances to listeners.
   *
   * @param applicationContext host ApplicationContext
   * @param payloadEvent PayloadApplicationEvent instance
   */
  public static void dispatchPayloadDomainEvent(
      final Object applicationContext,
      final Object payloadEvent) {
    try {
      final Object payload = payloadEvent.getClass().getMethod("getPayload").invoke(payloadEvent);
      if (payload instanceof BaseEntityEvent<?> domainEvent) {
        routeEntityDomainEvent(applicationContext, domainEvent);
      }
    } catch (final Exception ex) {
      log.debug("Domain event payload routing skipped: {}", ex.getMessage());
    }
  }

  /**
   * Routes a BaseEntityEvent to outbox, SSE, WebSocket, and Webhook listeners.
   *
   * @param applicationContext host ApplicationContext
   * @param domainEvent BaseEntityEvent instance
   */
  public static void routeEntityDomainEvent(
      final Object applicationContext,
      final BaseEntityEvent<?> domainEvent) {
    final TransactionalOutboxHelper outbox = SpringRuntimeBridge.getBean(
        applicationContext, TransactionalOutboxHelper.class
    );
    if (Objects.nonNull(outbox)) {
      outbox.onDomainEvent(domainEvent);
    }
    if (domainEvent instanceof EntityCreatedEvent<?> created) {
      routeCreatedEvent(applicationContext, created);
      return;
    }
    if (domainEvent instanceof EntityUpdatedEvent<?> updated) {
      routeUpdatedEvent(applicationContext, updated);
      return;
    }
    if (domainEvent instanceof EntityDeletedEvent<?> deleted) {
      routeDeletedEvent(applicationContext, deleted);
      return;
    }
    if (domainEvent instanceof EntityStateChangedEvent<?> stateChanged) {
      routeStateChangedEvent(applicationContext, stateChanged);
    }
  }

  /**
   * Routes EntityCreatedEvent to SSE, WebSocket, and Webhook listeners.
   *
   * @param applicationContext host ApplicationContext
   * @param created EntityCreatedEvent instance
   */
  public static void routeCreatedEvent(
      final Object applicationContext,
      final EntityCreatedEvent<?> created) {
    final EntityEventSseBroadcasterListener sse = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventSseBroadcasterListener.class
    );
    if (Objects.nonNull(sse)) {
      sse.onEntityCreated(created);
    }
    final EntityEventWebSocketBroadcasterListener ws = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebSocketBroadcasterListener.class
    );
    if (Objects.nonNull(ws)) {
      ws.onEntityCreated(created);
    }
    final EntityEventWebhookDispatcherListener webhook = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebhookDispatcherListener.class
    );
    if (Objects.nonNull(webhook)) {
      webhook.handleEntityCreated(created);
    }
  }

  /**
   * Routes EntityUpdatedEvent to SSE, WebSocket, and Webhook listeners.
   *
   * @param applicationContext host ApplicationContext
   * @param updated EntityUpdatedEvent instance
   */
  public static void routeUpdatedEvent(
      final Object applicationContext,
      final EntityUpdatedEvent<?> updated) {
    final EntityEventSseBroadcasterListener sse = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventSseBroadcasterListener.class
    );
    if (Objects.nonNull(sse)) {
      sse.onEntityUpdated(updated);
    }
    final EntityEventWebSocketBroadcasterListener ws = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebSocketBroadcasterListener.class
    );
    if (Objects.nonNull(ws)) {
      ws.onEntityUpdated(updated);
    }
    final EntityEventWebhookDispatcherListener webhook = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebhookDispatcherListener.class
    );
    if (Objects.nonNull(webhook)) {
      webhook.handleEntityUpdated(updated);
    }
  }

  /**
   * Routes EntityDeletedEvent to SSE, WebSocket, and Webhook listeners.
   *
   * @param applicationContext host ApplicationContext
   * @param deleted EntityDeletedEvent instance
   */
  public static void routeDeletedEvent(
      final Object applicationContext,
      final EntityDeletedEvent<?> deleted) {
    final EntityEventSseBroadcasterListener sse = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventSseBroadcasterListener.class
    );
    if (Objects.nonNull(sse)) {
      sse.onEntityDeleted(deleted);
    }
    final EntityEventWebSocketBroadcasterListener ws = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebSocketBroadcasterListener.class
    );
    if (Objects.nonNull(ws)) {
      ws.onEntityDeleted(deleted);
    }
    final EntityEventWebhookDispatcherListener webhook = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebhookDispatcherListener.class
    );
    if (Objects.nonNull(webhook)) {
      webhook.handleEntityDeleted(deleted);
    }
  }

  /**
   * Routes EntityStateChangedEvent to SSE, WebSocket, and Webhook listeners.
   *
   * @param applicationContext host ApplicationContext
   * @param stateChanged EntityStateChangedEvent instance
   */
  public static void routeStateChangedEvent(
      final Object applicationContext,
      final EntityStateChangedEvent<?> stateChanged) {
    final EntityEventSseBroadcasterListener sse = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventSseBroadcasterListener.class
    );
    if (Objects.nonNull(sse)) {
      sse.onEntityStateChanged(stateChanged);
    }
    final EntityEventWebSocketBroadcasterListener ws = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebSocketBroadcasterListener.class
    );
    if (Objects.nonNull(ws)) {
      ws.onEntityStateChanged(stateChanged);
    }
    final EntityEventWebhookDispatcherListener webhook = SpringRuntimeBridge.getBean(
        applicationContext, EntityEventWebhookDispatcherListener.class
    );
    if (Objects.nonNull(webhook)) {
      webhook.handleStateChanged(stateChanged);
    }
  }
}
