package io.github.natswarchuan.module.security.dto;

import io.github.natswarchuan.module.security.helper.FieldMaskingExecutionHelper;
import java.util.Set;
import lombok.Builder;
import lombok.Getter;

/**
 * Parameter object encapsulating class, field, roles, and execution helper for human-policy checks.
 *
 * @author NatswarChuan
 * @version 0.1.5
 * @since 2026-12-27
 */
@Getter
@Builder
public class FieldPolicyCheckDto {

  /** Field declaring class. */
  private final Class<?> targetClass;

  /** Target attribute name. */
  private final String fieldName;

  /** Active caller authority roles. */
  private final Set<String> userRoles;

  /** Field masking execution helper. */
  private final FieldMaskingExecutionHelper executionHelper;
}
