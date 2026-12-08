package io.github.natswarchuan.core.proxy.dto;

import java.lang.reflect.Method;
import lombok.Builder;
import lombok.Getter;

/**
 * Immutable ThreadLocal snapshot capturing outer proxy dispatch metadata prior to nested proxy
 * execution so invocations restore previous thread state cleanly.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
@Getter
@Builder
public final class ProxyThreadLocalSnapshotDto {

  private final Class<?> previousControllerInterface;
  private final Method previousInvokedMethod;
  private final Object[] previousInvocationArgs;
  private final String previousDataSourceKey;
}
