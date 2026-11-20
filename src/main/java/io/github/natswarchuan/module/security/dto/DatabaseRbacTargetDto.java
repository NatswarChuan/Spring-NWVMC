package io.github.natswarchuan.module.security.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Strongly-typed target descriptor grouping entity class, invoked method name, and optional field
 * name for database RBAC rule evaluation within three-parameter method boundaries.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseRbacTargetDto {

  private Class<?> entityClass;
  private String methodName;
  private String fieldName;
}
