package io.github.natswarchuan.subresource.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Standard DTO encapsulating the resolved data and traversal metadata
 * for arbitrary-depth nested sub-resource RESTful queries.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Getter
@Setter
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Arbitrary depth nested sub-resource navigation report")
public class SubResourceTraversalResultDto {

  @Schema(description = "Primary key UUIDv7 of root parent entity", example = "0192f58d-7c2e-7cb3-bf91-88f28fa72db9")
  private String rootEntityId;

  @Schema(description = "Class name of root entity", example = "CustomerOrder")
  private String rootEntityName;

  @Schema(description = "Full traversed sub-resource path", example = "items/0192f58d-7c2e-7cb3-bf91-88f28fa72dc0")
  private String subResourcePath;

  @Schema(description = "Total depth of resolved segments", example = "2")
  private int traversalDepth;

  @Schema(description = "Whether target resolved to a collection or single entity instance", example = "true")
  private boolean collection;

  @Schema(description = "Total elements if target is a collection", example = "3")
  private int totalElements;

  @Schema(description = "Resolved sub-resource payload data")
  private Object data;

  @Builder.Default
  @Schema(description = "Breadcrumb segment path hierarchy")
  private List<String> breadcrumbs = Collections.emptyList();

  @Schema(description = "Timestamp when traversal resolution completed")
  private Instant evaluatedAt;
}

