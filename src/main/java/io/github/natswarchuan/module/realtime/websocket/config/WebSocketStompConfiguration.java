package io.github.natswarchuan.module.realtime.websocket.config;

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
public class WebSocketStompConfiguration {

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
      final Method addEndpoint = registry.getClass().getMethod("addEndpoint", String[].class);
      final Object registration = addEndpoint.invoke(registry, (Object) new String[]{WebSocketStompConstant.WS_ENDPOINT});
      if (Objects.nonNull(registration)) {
        final Method setAllowed = registration.getClass().getMethod("setAllowedOriginPatterns", String[].class);
        setAllowed.invoke(registration, (Object) new String[]{"*"});
      }
    } catch (final Exception ex) {
      log.debug("Reflective STOMP endpoint registration failed: {}", ex.getMessage());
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
      final Method enableBroker = registry.getClass().getMethod("enableSimpleBroker", String[].class);
      enableBroker.invoke(registry, (Object) new String[]{WebSocketStompConstant.TOPIC_PREFIX, WebSocketStompConstant.QUEUE_PREFIX});
      final Method setPrefixes = registry.getClass().getMethod("setApplicationDestinationPrefixes", String[].class);
      setPrefixes.invoke(registry, (Object) new String[]{WebSocketStompConstant.APP_PREFIX});
    } catch (final Exception ex) {
      log.debug("Reflective message broker configuration failed: {}", ex.getMessage());
    }
  }
}
