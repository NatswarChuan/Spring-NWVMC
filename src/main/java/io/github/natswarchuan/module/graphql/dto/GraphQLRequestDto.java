package io.github.natswarchuan.module.graphql.dto;

import java.util.Collections;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data Transfer Object encapsulating an incoming GraphQL HTTP request payload.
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
public class GraphQLRequestDto {

  /** The GraphQL query, mutation, or subscription document string. */
  private String query;

  /** Optional name of the specific operation to execute if multiple are present in document. */
  private String operationName;

  /** Optional key-value variables passed to parameterize the GraphQL operation. */
  @Builder.Default
  private Map<String, Object> variables = Collections.emptyMap();
}

