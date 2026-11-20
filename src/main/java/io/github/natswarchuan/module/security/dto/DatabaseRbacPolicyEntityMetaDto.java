package io.github.natswarchuan.module.security.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Resolved property bindings for a {@code @SecurityPolicyEntity} class.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class DatabaseRbacPolicyEntityMetaDto {

  private Class<?> policyEntityClass;
  private String resourceProperty;
  private String actionProperty;
  private String allowedRolesProperty;
  private String effectProperty;
  private int priority;
}
