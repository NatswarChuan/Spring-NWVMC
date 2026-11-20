package io.github.natswarchuan.module.realtime.websocket.config;


import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise WebSocket and STOMP message broker configuration.
 *
 * <p>Enables full-duplex bi-directional communication allowing frontend clients to subscribe
 * to real-time entity updates, state transitions, and audit changes via {@code /topic/{entityName}/...}.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public class WebSocketStompConfig {

  /**
   * Registers the primary STOMP handshake endpoint with permissive CORS for enterprise frontends.
   *
   * @param registry STOMP endpoint registry
   */
  public void registerStompEndpoints(final Object registry) {
    if (Objects.isNull(registry)) {
      return;
    }
    try {
      final Method addEndpoint = ReflectionMetadataCacheUtil.resolveMethod(
          registry.getClass(), CommonConstant.STR_ADD_ENDPOINT, String[].class);
      final Object registration = addEndpoint.invoke(registry, (Object) new String[]{WebSocketStompConstant.WS_ENDPOINT});
      if (Objects.nonNull(registration)) {
        final Method setAllowed = ReflectionMetadataCacheUtil.resolveMethod(
            registration.getClass(), CommonConstant.STR_SET_ALLOWED_ORIGIN_PATTERNS, String[].class);
        setAllowed.invoke(registration, (Object) new String[]{CommonConstant.STR_SYMBOL_15});
      }
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_STOMP_ENDPOINT_REGISTRATI, ex.getMessage(), ex);
    }
  }

  /**
   * Configures in-memory message broker prefixes for topic broadcasts and application destinations.
   *
   * @param registry message broker registry
   */
  public void configureMessageBroker(final Object registry) {
    if (Objects.isNull(registry)) {
      return;
    }
    try {
      final Method enableBroker = ReflectionMetadataCacheUtil.resolveMethod(
          registry.getClass(), CommonConstant.STR_ENABLE_SIMPLE_BROKER, String[].class);
      enableBroker.invoke(registry, (Object) new String[]{WebSocketStompConstant.TOPIC_PREFIX, WebSocketStompConstant.QUEUE_PREFIX});
      final Method setPrefixes = ReflectionMetadataCacheUtil.resolveMethod(
          registry.getClass(), CommonConstant.STR_SET_APPLICATION_DESTINATION_PREFIXES, String[].class);
      setPrefixes.invoke(registry, (Object) new String[]{WebSocketStompConstant.APP_PREFIX});
    } catch (final Exception ex) {
      log.debug(CommonConstant.STR_REFLECTIVE_MESSAGE_BROKER_CONFIGURAT, ex.getMessage(), ex);
    }
  }
}
