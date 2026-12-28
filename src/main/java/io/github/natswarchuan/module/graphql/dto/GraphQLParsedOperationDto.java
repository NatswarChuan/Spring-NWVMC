package io.github.natswarchuan.module.graphql.dto;

import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Parsed top-level GraphQL operation node capturing optional alias, resolved operation field name,
 * raw argument clause, and balanced nested selection text.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class GraphQLParsedOperationDto {

  /** Optional client alias specified as {@code alias: operationName}. */
  private String alias;

  /** Resolved GraphQL operation name (e.g. {@code getOrder}, {@code listOrders}). */
  private String operationName;

  /** Raw parenthesized argument string excluding outer parentheses. */
  private String argsString;

  /** Balanced inner selection set text excluding outer curly braces. */
  private String fieldsString;

  /** Returns alias key when present, otherwise the operation name. */
  public String resolveResponseKey() {
    if (Objects.isNull(alias)) {
      return operationName;
    }
    if (alias.isBlank()) {
      return operationName;
    }
    return alias;
  }
}
