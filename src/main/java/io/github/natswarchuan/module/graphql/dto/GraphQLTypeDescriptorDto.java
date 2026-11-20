package io.github.natswarchuan.module.graphql.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Strongly typed GraphQL introspection descriptor representing a registered entity schema type.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GraphQLTypeDescriptorDto {

  /** Entity class simple name exposed in GraphQL SDL. */
  private String name;

  /** RESTful base endpoint path bound to the entity controller. */
  private String endpointBasePath;

  /** Exportable basic scalar attribute names. */
  private List<String> fields;
}
