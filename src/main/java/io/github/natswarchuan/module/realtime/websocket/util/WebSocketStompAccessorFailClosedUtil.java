package io.github.natswarchuan.module.realtime.websocket.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.realtime.websocket.constant.WebSocketStompConstant;
import java.lang.reflect.Method;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

/**
 * Pure fail-closed STOMP header accessor wrapper throwing {@link AccessDeniedBusinessException}
 * when {@code StompHeaderAccessor#wrap} fails or returns {@code null}.
 *
 * @author NatswarChuan
 * @version 0.1.6
 * @since 2026-12-28
 */
@Slf4j
public final class WebSocketStompAccessorFailClosedUtil {

  private WebSocketStompAccessorFailClosedUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /** Wraps a raw Spring {@code Message} fail-closed so unparseable frames never bypass auth. */
  public static Object wrapOrDeny(final Object message) {
    final Object accessor = wrapNullable(message);
    if (Objects.nonNull(accessor)) {
      return accessor;
    }
    log.error(
        WebSocketStompConstant.LOG_ERROR_STOMP_INTERCEPTOR,
        WebSocketStompConstant.CLASS_STOMP_HEADER_ACCESSOR);
    throw new AccessDeniedBusinessException(
        WebSocketStompConstant.OP_STOMP_FRAME_AUTH, WebSocketStompConstant.METHOD_WRAP);
  }

  /** Attempts reflective wrapping returning {@code null} on failure (for diagnostics/tests). */
  public static Object wrapNullable(final Object message) {
    try {
      final Class<?> accessorClass =
          ReflectionMetadataCacheUtil.resolveClass(
              WebSocketStompConstant.CLASS_STOMP_HEADER_ACCESSOR);
      if (Objects.isNull(accessorClass)) {
        return null;
      }
      final Class<?> messageClass = message.getClass();
      for (final Method method : accessorClass.getMethods()) {
        if (!Objects.equals(method.getName(), WebSocketStompConstant.METHOD_WRAP)) {
          continue;
        }
        if (method.getParameterCount() != CommonConstant.ONE) {
          continue;
        }
        if (method.getParameterTypes()[CommonConstant.ZERO].isAssignableFrom(messageClass)) {
          return method.invoke(null, message);
        }
      }
      return null;
    } catch (final Exception ex) {
      log.error(WebSocketStompConstant.LOG_ERROR_STOMP_INTERCEPTOR, ex.getMessage(), ex);
      return null;
    }
  }
}
