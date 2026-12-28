package io.github.natswarchuan.common.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying reflective type-resolution, SpEL variable binding, and validation
 * exception construction inputs.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class ReflectionTypeResolutionDto {

  /** Jackson ObjectMapper for JavaType construction. */
  private final ObjectMapper objectMapper;

  /** Resolved entity or DTO override class. */
  private final Class<?> entityClass;

  /** Erased parameter class. */
  private final Class<?> paramType;

  /** Generic parameter type descriptor. */
  private final Type genericParamType;

  /** Target SpEL evaluation context object. */
  private final Object context;

  /** Cached {@code setVariable} method handle. */
  private final Method setVariableMethod;

  /** Declared parameter name array. */
  private final String[] paramNames;

  /** Invocation argument array. */
  private final Object[] args;

  /** Spring {@code BeanPropertyBindingResult} implementation class. */
  private final Class<?> bindingResultImplClass;

  /** Spring {@code MethodArgumentNotValidException} class. */
  private final Class<?> exceptionClass;

  /** Constructor parameter classes for validation exception instantiation. */
  private final Class<?>[] ctorTypes;

  /** Spring {@code MethodParameter} object. */
  private final Object parameter;
}
