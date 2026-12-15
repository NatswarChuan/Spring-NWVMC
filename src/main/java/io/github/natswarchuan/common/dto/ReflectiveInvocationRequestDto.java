package io.github.natswarchuan.common.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object describing a reflective method invocation target, signature, and arguments.
 *
 * @author NatswarChuan
 * @version 0.1.3
 * @since 2026-12-15
 */
@Getter
@Builder
public final class ReflectiveInvocationRequestDto {

  /** Target object instance receiving the method call. */
  private final Object target;

  /** Declared method name to resolve and invoke. */
  private final String methodName;

  /** Ordered parameter classes matching the overloaded target method. */
  private final Class<?>[] paramTypes;

  /** Ordered runtime arguments passed to the target method. */
  private final Object[] args;
}
