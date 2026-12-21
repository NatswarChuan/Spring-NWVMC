package io.github.natswarchuan.module.security.dto;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import lombok.Builder;
import lombok.Getter;

/**
 * Immutable state bundle carrying caller authorities and cycle-guard tracking during recursive
 * outbound {@code @FieldSecurity} masking.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@Getter
@Builder
public final class FieldMaskingTraversalDto {

  private final Set<String> userRoles;
  private final Set<Object> visited;

  /**
   * Creates a fresh traversal context with an identity-based visited set.
   *
   * @param userRoles active caller authorities
   * @return initialized traversal state DTO
   */
  public static FieldMaskingTraversalDto create(final Set<String> userRoles) {
    return FieldMaskingTraversalDto.builder()
        .userRoles(userRoles)
        .visited(Collections.newSetFromMap(new IdentityHashMap<>()))
        .build();
  }
}
