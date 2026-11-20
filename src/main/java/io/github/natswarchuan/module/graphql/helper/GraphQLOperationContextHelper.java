package io.github.natswarchuan.module.graphql.helper;

import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.helper.DynamicSchemaProjectionHelper;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Aggregator component bundling core introspection, CRUD, and projection dependencies for {@link
 * DynamicGraphQLExecutionHelper} while strictly adhering to the 3-parameter constructor ceiling.
 *
 * @author NatswarChuan
 * @version 0.0.3
 * @since 2026-11-20
 */
@Getter
@AutoComponent
@RequiredArgsConstructor
public final class GraphQLOperationContextHelper {

  private final EntityMetadataIntrospectorHelper introspectorHelper;
  private final DynamicEntityCrudService crudService;
  private final DynamicSchemaProjectionHelper projectionHelper;
}
