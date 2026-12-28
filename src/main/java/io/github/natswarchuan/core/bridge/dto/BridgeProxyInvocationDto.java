package io.github.natswarchuan.core.bridge.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.natswarchuan.exception.handler.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.reflect.Method;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying dynamic JDK proxy invocation arguments across WebMVC and Spring bridges.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class BridgeProxyInvocationDto {

  /** Target delegate instance or ApplicationContext. */
  private final Object target;

  /** Optional validator instance for WebMvcConfigurer binding. */
  private final Object validator;

  /** Optional Jackson ObjectMapper instance. */
  private final ObjectMapper objectMapper;

  /** Optional GlobalExceptionHandler instance. */
  private final GlobalExceptionHandler exceptionHandler;

  /** Optional servlet response instance. */
  private final HttpServletResponse response;

  /** Optional ModelAndView or auxiliary runtime class. */
  private final Class<?> targetClass;

  /** Optional caught throwable for exception resolution. */
  private final Throwable throwable;

  /** Dynamic proxy instance receiving the invocation. */
  private final Object proxy;

  /** Invoked Java method descriptor. */
  private final Method method;

  /** Raw invocation argument array. */
  private final Object[] args;
}
