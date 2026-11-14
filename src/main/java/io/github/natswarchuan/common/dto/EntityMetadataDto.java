package io.github.natswarchuan.common.dto;

import java.util.Collections;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Data transfer object encapsulating introspected JPA entity metadata,
 * including direct attributes, eager relationship graphs, and supported query operators.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-02
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class EntityMetadataDto {

  /** Simple class name of the target entity. */
  private String entityName;

  /** Base RESTful URI path bound to the entity controller proxy. */
  private String endpointBasePath;

  /** Name of the entity primary key field. */
  private String idFieldName;

  /** List of direct basic attribute names defined on the entity. */
  @Builder.Default
  private List<String> basicFields = Collections.emptyList();

  /** List of singular eager relations (ManyToOne, OneToOne) eligible for JOIN FETCH. */
  @Builder.Default
  private List<String> singularEagerRelations = Collections.emptyList();

  /** List of collection eager relations (OneToMany, ManyToMany) eligible for EntityGraph. */
  @Builder.Default
  private List<String> collectionEagerRelations = Collections.emptyList();

  /** Detailed descriptors of all defined entity associations. */
  @Builder.Default
  private List<RelationshipMetadataDto> relationships = Collections.emptyList();

  /** List of dynamic filter operators supported by this entity. */
  @Builder.Default
  private List<String> supportedOperators = Collections.emptyList();
}
