package io.github.natswarchuan.module.security.dto;

import java.util.Collections;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Compiled permission descriptor loaded from a {@code @SecurityPermissionEntity} row.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-15
 */
@Getter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class DatabasePermissionDefinitionDto {

  private String code;
  private String resource;
  private String action;

  @Builder.Default private Set<String> fieldMasks = Collections.emptySet();
}
