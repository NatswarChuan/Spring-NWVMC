package io.github.natswarchuan.module.graphql.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Strongly typed GraphQL {@code __schema} introspection payload listing all discovered entity types.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GraphQLSchemaIntrospectionDto {

  /** Collection of GraphQL type metadata descriptors for registered entities. */
  private List<GraphQLTypeDescriptorDto> types;
}
