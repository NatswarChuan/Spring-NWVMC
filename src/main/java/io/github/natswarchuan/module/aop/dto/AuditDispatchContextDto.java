package io.github.natswarchuan.module.aop.dto;

import java.util.Map;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object encapsulating AOP mutation audit event dispatch arguments.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class AuditDispatchContextDto {

  /** Target JPA entity class. */
  private final Class<?> entityClass;

  /** Intercepted service method name. */
  private final String methodName;

  /** Returned entity or mutation result object. */
  private final Object result;

  /** Original intercepted invocation arguments. */
  private final Object[] args;

  /** Pre-mutation field snapshot map. */
  private final Map<String, String> beforeState;
}
