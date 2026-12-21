package io.github.natswarchuan.module.graphql.dto;

import java.util.Collections;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data Transfer Object representing the standardized GraphQL HTTP response specification.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class GraphQLResponseDto {

  /** The execution result payload map matching the queried field hierarchy. */
  private Object data;

  /** List of errors encountered during GraphQL document parsing, validation, or execution. */
  @Builder.Default
  private List<String> errors = Collections.emptyList();

  /** Optional typed error extension metadata (e.g. mapped HTTP status for 401/403). */
  private GraphQLErrorExtensionDto extensions;
}

