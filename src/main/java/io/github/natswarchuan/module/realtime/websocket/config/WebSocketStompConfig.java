package io.github.natswarchuan.module.realtime.websocket.config;


import io.github.natswarchuan.common.constant.BridgeConstant;
import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoBean;
import io.github.natswarchuan.core.annotation.AutoConfigurationBean;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import io.github.natswarchuan.module.realtime.websocket.dto.WebSocketHandshakeProxyRequestDto;
import io.github.natswarchuan.module.realtime.websocket.util.WebSocketSecurityUtil;
import io.github.natswarchuan.module.realtime.websocket.util.WebSocketStompChannelAuthUtil;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Enterprise WebSocket and STOMP message broker configuration.
 *
 * <p>Enables full-duplex bi-directional communication allowing frontend clients to subscribe to
 * real-time entity updates, state transitions, and audit changes via {@code /topic/{entityName}/...}
 * and automatically bridges into Spring WebSocket's {@code WebSocketMessageBrokerConfigurer} when
 * {@code spring-boot-starter-websocket} is on the classpath.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-11-07
 */
@Slf4j
@AutoConfigurationBean
public class WebSocketStompConfig {

  private final ControllerToApiProperties frameworkProperties;
  private final JwtTokenProviderHelper jwtTokenProviderHelper;
  private final EntityMetadataIntrospectorHelper entityMetadataIntrospectorHelper;

  /** Backward-compatible constructor for standalone WebSocket configuration tests. */
  public WebSocketStompConfig() {
    this(null, null, null);
  }

  /** Backward-compatible 2-arg constructor applying origins and JWT handshakes. */
  public WebSocketStompConfig(
      final ControllerToApiProperties frameworkProperties,
      final JwtTokenProviderHelper jwtTokenProviderHelper) {
    this(frameworkProperties, jwtTokenProviderHelper, null);
  }

  /** Primary DI constructor enforcing origin, JWT handshake, and STOMP entity-topic RBAC. */
  public WebSocketStompConfig(
      final ControllerToApiProperties frameworkProperties,
      final JwtTokenProviderHelper jwtTokenProviderHelper,
      final EntityMetadataIntrospectorHelper entityMetadataIntrospectorHelper) {
    this.frameworkProperties = frameworkProperties;
    this.jwtTokenProviderHelper = jwtTokenProviderHelper;
    this.entityMetadataIntrospectorHelper = entityMetadataIntrospectorHelper;
  }

  /**
   * Registers the pure-Java {@code WebSocketMessageBrokerConfigurer} proxy bean when {@code
   * spring-websocket} is available so STOMP endpoints, allowed origins, and JWT handshake checks
   * activate automatically without compile-time Spring WebSocket imports.
   *
   * @return dynamic proxy implementing {@code WebSocketMessageBrokerConfigurer}, or {@code null}
   */
  @AutoBean(targetTypeName = BridgeConstant.CLASS_WEBSOCKET_MESSAGE_BROKER_CONFIGURER)
  public Object webSocketMessageBrokerConfigurer() {
    return WebSocketSecurityUtil.createMessageBrokerConfigurerProxy(this);
  }

  /**
   * Registers the primary STOMP handshake endpoint with configured allowed origins and handshake
   * security validation.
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
        final String[] allowedOrigins =
            WebSocketSecurityUtil.resolveAllowedOriginPatterns(this.frameworkProperties);
        setAllowed.invoke(registration, (Object) allowedOrigins);
        WebSocketSecurityUtil.attachHandshakeInterceptorIfPresent(
            registration, this.frameworkProperties, this.jwtTokenProviderHelper);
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

  /**
   * Registers the pure-Java {@code ChannelInterceptor} enforcing STOMP frame authentication and
   * tenant topic namespace isolation on inbound client channels.
   *
   * @param registration Spring {@code ChannelRegistration} instance
   */
  public void configureClientInboundChannel(final Object registration) {
    final java.util.function.Function<String, Class<?>> resolver = buildEntityResolver();
    WebSocketStompChannelAuthUtil.attachChannelAuthInterceptor(
        registration,
        WebSocketHandshakeProxyRequestDto.builder()
            .properties(this.frameworkProperties)
            .jwtHelper(this.jwtTokenProviderHelper)
            .entityResolver(resolver)
            .build());
  }

  /** Builds optional entity class resolver from injected metadata introspector. */
  public java.util.function.Function<String, Class<?>> buildEntityResolver() {
    if (Objects.isNull(this.entityMetadataIntrospectorHelper)) {
      return null;
    }
    return this.entityMetadataIntrospectorHelper::resolveEntityClassByName;
  }
}
