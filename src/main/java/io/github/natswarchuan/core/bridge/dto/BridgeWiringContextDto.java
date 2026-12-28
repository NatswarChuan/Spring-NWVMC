package io.github.natswarchuan.core.bridge.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.core.bridge.TransactionCallback;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying reflective wiring inputs for binder, filter, transaction, and security bridges.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class BridgeWiringContextDto {

  /** Primary target object (environment, adapter, unwrapped filter, configurer, or template). */
  private final Object target;

  /** Secondary object (objectMapper, newFilterChainProxy, entryPointProxy, or callbackInterface). */
  private final Object secondary;

  /** Tertiary object (validator or deniedHandlerProxy). */
  private final Object tertiary;

  /** Primary reflected class descriptor (binderClass, adapterClass, or entryPointInterface). */
  private final Class<?> primaryClass;

  /** Secondary reflected class descriptor (targetClass or deniedHandlerInterface). */
  private final Class<?> secondaryClass;

  /** Reflected field descriptor when traversing filter delegates. */
  private final Field field;

  /** Reflected method descriptor when invoking transactional templates. */
  private final Method method;

  /** String qualifier (property prefix or class name). */
  private final String name;

  /** Optional Jackson ObjectMapper. */
  private final ObjectMapper objectMapper;

  /** Optional transactional callback. */
  private final TransactionCallback<?> callback;
}
