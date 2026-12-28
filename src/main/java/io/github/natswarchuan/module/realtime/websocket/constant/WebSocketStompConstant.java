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

  /** Debug log emitted when owner-scoped RLS entity broadcasts are suppressed from shared topics. */
  public static final String LOG_OWNER_BROADCAST_SUPPRESSED =
      "Suppressed shared STOMP broadcast for owner-scoped entity={}, event={} to prevent cross-user leakage";

  /** Error message emitted when STOMP channel interceptor proxy cannot be registered. */
  public static final String MSG_STOMP_INTERCEPTOR_FAILED =
      "Failed to register STOMP ChannelInterceptor security proxy";

  /** Error message emitted when a client attempts to SEND directly to a broker /topic destination. */
  public static final String MSG_STOMP_CLIENT_SEND_FORBIDDEN =
      "Direct client SEND to /topic/** broker destinations is forbidden";

  /** Error message emitted when a STOMP subscription lacks required entity role or tenant binding. */
  public static final String MSG_STOMP_SUBSCRIBE_FORBIDDEN =
      "STOMP SUBSCRIBE access denied for destination";

  /** Error code emitted on forbidden STOMP operations. */
  public static final String ERR_STOMP_FORBIDDEN = "error.security.forbidden";

  /** Method name setting authenticated principal on {@code StompHeaderAccessor}. */
  public static final String METHOD_SET_USER = "setUser";

  /** Error log emitted when WebSocket ChannelInterceptor proxy registration fails closed. */
  public static final String LOG_ERROR_STOMP_INTERCEPTOR =
      "Fail-closed WebSocket security error: unable to register ChannelInterceptor proxy: {}";

  /** Warning hint directing browser clients to STOMP CONNECT auth when ?token= is disabled. */
  public static final String LOG_WARN_WS_QUERY_TOKEN_REJECTED =
      "Rejected WebSocket handshake ?token= query parameter because websocket-allow-query-token=false; send Authorization Bearer in STOMP CONNECT frame or enable opt-in flag in dev.";

  /** Allowed safe tenant identifier pattern blocking STOMP wildcards and traversal characters. */
  public static final String REGEX_SAFE_TENANT_SEGMENT = "^[A-Za-z0-9._-]+$";

  /** Pre-compiled tenant identifier allowlist pattern for STOMP destination validation. */
  public static final java.util.regex.Pattern PATTERN_SAFE_TENANT_SEGMENT =
      java.util.regex.Pattern.compile(REGEX_SAFE_TENANT_SEGMENT);

  /** Disallowed STOMP destination wildcard/traversal tokens. */
  public static final java.util.List<String> DISALLOWED_DESTINATION_TOKENS =
      java.util.List.of("*", "#", "?", "[", "..", "%2e", "//", "%2f", "%5c", "%2a", "%23", "\\");

  /** Error message when STOMP subscription lacks owning entity read permission. */
  public static final String MSG_STOMP_ENTITY_ROLE_DENIED =
      "STOMP SUBSCRIBE denied: missing required entity read role";

  /** Error message when multi-tenant STOMP subscription lacks a bound tenant context. */
  public static final String MSG_STOMP_UNBOUND_TENANT_DENIED =
      "STOMP SUBSCRIBE denied: bound tenant is required for @MultiTenant entity topic";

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

