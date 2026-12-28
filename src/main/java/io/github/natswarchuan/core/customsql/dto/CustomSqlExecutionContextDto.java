package io.github.natswarchuan.core.customsql.dto;

import io.github.natswarchuan.core.annotation.CustomQuery;
import io.github.natswarchuan.core.bridge.RuntimeContext;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object carrying custom SQL execution and dynamic provider invocation metadata.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class CustomSqlExecutionContextDto {

  /** Active framework runtime context. */
  private final RuntimeContext context;

  /** Custom query annotation metadata. */
  private final CustomQuery customQuery;

  /** Target SQL provider class. */
  private final Class<?> providerClass;

  /** Query or provider method name. */
  private final String methodName;

  /** Sanitized SQL statement text. */
  private final String sql;

  /** Named SQL parameter bindings. */
  private final Map<String, Object> paramMap;

  /** Whether SQL uses native syntax instead of JPQL. */
  private final boolean nativeQuery;

  /** Target mapped projection class. */
  private final Class<?> targetClass;

  /** Whether endpoint returns a collection of rows. */
  private final boolean collectionResult;
}
