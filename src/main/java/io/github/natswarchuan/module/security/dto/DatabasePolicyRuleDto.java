package io.github.natswarchuan.module.security.dto;

import java.util.Collections;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Compiled authorization rule loaded from a {@code @SecurityPolicyEntity} row.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class DatabasePolicyRuleDto {

  private String resource;
  private String action;
  private String effect;
  private int priority;

  @Builder.Default private Set<String> allowedRoles = Collections.emptySet();
}
