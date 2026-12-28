package io.github.natswarchuan.module.realtime.websocket.dto;

import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.module.security.helper.JwtTokenProviderHelper;
import java.lang.reflect.Method;
import java.util.function.Function;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object encapsulating dynamic {@code HandshakeInterceptor} proxy invocation context.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-15
 */
@Getter
@Builder
public final class WebSocketHandshakeProxyRequestDto {

  /** Dynamic {@code HandshakeInterceptor} proxy instance. */
  private final Object proxy;

  /** Invoked method metadata. */
  private final Method method;

  /** Raw invocation argument array. */
  private final Object[] args;

  /** Bound framework configuration properties. */
  private final ControllerToApiProperties properties;

  /** Optional JWT token validation helper. */
  private final JwtTokenProviderHelper jwtHelper;

  /** Optional entity class resolver enforcing STOMP SUBSCRIBE topic RBAC. */
  private final Function<String, Class<?>> entityResolver;
}
