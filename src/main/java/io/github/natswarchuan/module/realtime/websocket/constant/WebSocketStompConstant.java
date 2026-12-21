package io.github.natswarchuan.module.realtime.websocket.constant;

import io.github.natswarchuan.common.constant.CommonConstant;

/**
 * Constants defining STOMP WebSocket broker destinations, prefixes, and topic patterns.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public final class WebSocketStompConstant {

  private WebSocketStompConstant() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** STOMP handshake WebSocket connection endpoint URL. */
  public static final String WS_ENDPOINT = "/ws-connect";

  /** Outgoing broadcast topic prefix for public subscriptions. */
  public static final String TOPIC_PREFIX = "/topic";

  /** Outgoing user queue prefix for point-to-point private messages. */
  public static final String QUEUE_PREFIX = "/queue";

  /** Incoming message prefix routed to message-handling methods. */
  public static final String APP_PREFIX = "/app";

  /** Sub-topic suffix for entity creation broadcast events. */
  public static final String SUFFIX_CREATED = "/created";

  /** Sub-topic suffix for entity update broadcast events. */
  public static final String SUFFIX_UPDATED = "/updated";

  /** Sub-topic suffix for entity deletion broadcast events. */
  public static final String SUFFIX_DELETED = "/deleted";

  /** Sub-topic suffix for entity state transition broadcast events. */
  public static final String SUFFIX_STATE_CHANGED = "/state-changed";

  /** Log message starting WebSocket broadcast. */
  public static final String LOG_START_WS_BROADCAST = "Broadcasting real-time STOMP event: topic={}, entityClass={}";

  /** Log message completing WebSocket broadcast. */
  public static final String LOG_FINISH_WS_BROADCAST = "Finished real-time STOMP broadcast: topic={}";

  /** Default localhost CORS origin pattern when WebSocket allowed origins are unset. */
  public static final String DEFAULT_LOCALHOST_ORIGIN = "http://localhost:*";

  /** Default 127.0.0.1 loopback CORS origin pattern when WebSocket allowed origins are unset. */
  public static final String DEFAULT_LOOPBACK_ORIGIN = "http://127.0.0.1:*";

  /** Reflective Spring WebSocket HandshakeInterceptor interface name. */
  public static final String CLASS_HANDSHAKE_INTERCEPTOR =
      "org.springframework.web.socket.server.HandshakeInterceptor";

  /** Method name on StompWebSocketEndpointRegistration registering handshake interceptors. */
  public static final String METHOD_ADD_INTERCEPTORS = "addInterceptors";

  /** Method name on HandshakeInterceptor evaluated prior to HTTP protocol upgrade. */
  public static final String METHOD_BEFORE_HANDSHAKE = "beforeHandshake";

  /** Method name on ServerHttpRequest returning upgrade HTTP headers. */
  public static final String METHOD_GET_HEADERS = "getHeaders";

  /** Method name on HttpHeaders returning the first header value. */
  public static final String METHOD_GET_FIRST = "getFirst";

  /** Method name on ServerHttpRequest returning upgrade URI. */
  public static final String METHOD_GET_URI = "getURI";

  /** Query parameter prefix carrying bearer JWT tokens on WebSocket handshake URLs. */
  public static final String QUERY_TOKEN_PREFIX = "token=";

  /** Method name on WebSocketMessageBrokerConfigurer registering STOMP endpoints. */
  public static final String METHOD_REGISTER_STOMP_ENDPOINTS = "registerStompEndpoints";

  /** Method name on WebSocketMessageBrokerConfigurer configuring message broker prefixes. */
  public static final String METHOD_CONFIGURE_MESSAGE_BROKER = "configureMessageBroker";

  /** Method name on WebSocketMessageBrokerConfigurer configuring message converters. */
  public static final String METHOD_CONFIGURE_MESSAGE_CONVERTERS = "configureMessageConverters";

  /** Method name on WebSocketMessageBrokerConfigurer registering inbound channel interceptors. */
  public static final String METHOD_CONFIGURE_CLIENT_INBOUND_CHANNEL =
      "configureClientInboundChannel";

  /** Method name on ChannelRegistration registering ChannelInterceptor array. */
  public static final String METHOD_INTERCEPTORS = "interceptors";

  /** Method name on ChannelInterceptor inspecting inbound STOMP messages. */
  public static final String METHOD_PRE_SEND = "preSend";

  /** Reflective Spring Messaging ChannelInterceptor interface name. */
  public static final String CLASS_CHANNEL_INTERCEPTOR =
      "org.springframework.messaging.support.ChannelInterceptor";

  /** Reflective Spring Messaging StompHeaderAccessor class name. */
  public static final String CLASS_STOMP_HEADER_ACCESSOR =
      "org.springframework.messaging.simp.stomp.StompHeaderAccessor";

  /** Static wrap factory method name on StompHeaderAccessor. */
  public static final String METHOD_WRAP = "wrap";

  /** Getter returning STOMP command enum on StompHeaderAccessor. */
  public static final String METHOD_GET_COMMAND = "getCommand";

  /** Getter returning destination string on StompHeaderAccessor. */
  public static final String METHOD_GET_DESTINATION = "getDestination";

  /** Getter returning authenticated Principal on StompHeaderAccessor. */
  public static final String METHOD_GET_USER = "getUser";

  /** Getter returning first native STOMP header value on StompHeaderAccessor. */
  public static final String METHOD_GET_FIRST_NATIVE_HEADER = "getFirstNativeHeader";

  /** STOMP CONNECT command name. */
  public static final String CMD_CONNECT = "CONNECT";

  /** STOMP SUBSCRIBE command name. */
  public static final String CMD_SUBSCRIBE = "SUBSCRIBE";

  /** STOMP SEND command name. */
  public static final String CMD_SEND = "SEND";

  /** Default tenant header name checked on STOMP frames. */
  public static final String HEADER_TENANT_ID = "X-Tenant-ID";

  /** Diagnostic token for STOMP frame authorization failures. */
  public static final String OP_STOMP_FRAME_AUTH = "stompFrameAuth";

  /** Session attribute key storing authenticated WebSocket principal username. */
  public static final String ATTR_WS_PRINCIPAL = "nwvmc.ws.principal";

  /** Session attribute key storing authenticated WebSocket tenant identifier. */
  public static final String ATTR_WS_TENANT_ID = "nwvmc.ws.tenantId";

  /** Session attribute key storing authenticated WebSocket caller roles. */
  public static final String ATTR_WS_ROLES = "nwvmc.ws.roles";

  /** Getter returning session attributes map on {@code StompHeaderAccessor}. */
  public static final String METHOD_GET_SESSION_ATTRIBUTES = "getSessionAttributes";

  /** Log message starting WebSocket allowed origin pattern resolution. */
  public static final String LOG_START_RESOLVE_ORIGINS =
      "Starting WebSocket allowed origin pattern resolution";

  /** Log message finishing WebSocket allowed origin pattern resolution. */
  public static final String LOG_FINISH_RESOLVE_ORIGINS =
      "Finished WebSocket allowed origin pattern resolution with count={}";

  /** Log message starting WebSocket handshake authorization validation. */
  public static final String LOG_START_HANDSHAKE_AUTH =
      "Starting WebSocket STOMP handshake authorization check";

  /** Log message finishing WebSocket handshake authorization validation. */
  public static final String LOG_FINISH_HANDSHAKE_AUTH =
      "Finished WebSocket STOMP handshake authorization check: authorized={}";

  /** Log message starting dynamic {@code HandshakeInterceptor} registration. */
  public static final String LOG_START_ATTACH_INTERCEPTOR =
      "Starting dynamic HandshakeInterceptor attachment on STOMP registration";

  /** Log message finishing dynamic {@code HandshakeInterceptor} registration. */
  public static final String LOG_FINISH_ATTACH_INTERCEPTOR =
      "Finished dynamic HandshakeInterceptor attachment: attached={}";

  /** Log message starting {@code WebSocketMessageBrokerConfigurer} proxy creation. */
  public static final String LOG_START_BUILD_CONFIGURER_PROXY =
      "Starting WebSocketMessageBrokerConfigurer dynamic proxy creation";

  /** Log message finishing {@code WebSocketMessageBrokerConfigurer} proxy creation. */
  public static final String LOG_FINISH_BUILD_CONFIGURER_PROXY =
      "Finished WebSocketMessageBrokerConfigurer dynamic proxy creation: created={}";
}

