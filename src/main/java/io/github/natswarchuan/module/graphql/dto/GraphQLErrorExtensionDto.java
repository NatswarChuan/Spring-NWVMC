package io.github.natswarchuan.module.graphql.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Typed GraphQL error extensions payload surfacing mapped HTTP status codes cleanly alongside
 * GraphQL {@code errors} arrays for security-rejected operations.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class GraphQLErrorExtensionDto {

  /** Mapped HTTP status code (e.g. {@code 401} or {@code 403}) when security denies execution. */
  private Integer httpStatus;
}
