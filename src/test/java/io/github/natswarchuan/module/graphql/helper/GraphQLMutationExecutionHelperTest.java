package io.github.natswarchuan.module.graphql.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.helper.DynamicSchemaProjectionHelper;
import io.github.natswarchuan.core.helper.EntityCloneSnapshotHelper;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.graphql.util.GraphQLQueryGuardUtil;
import io.github.natswarchuan.testapp.entity.Product;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests verifying fail-closed default deny ({@code graphqlMutationsEnabled=false}) and opt-in
 * GraphQL mutation execution + SDL {@code type Mutation} emission.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-12-29
 */
public class GraphQLMutationExecutionHelperTest {

  @Test
  @DisplayName("Default settings deny GraphQL mutations and introspection and omit Mutation SDL")
  public void testDefaultDenyAndOmittedMutationSdl() {
    final ControllerToApiProperties defaultProps = new ControllerToApiProperties();
    assertThat(defaultProps.getSecurity().isGraphqlIntrospectionEnabled()).isFalse();
    assertThat(defaultProps.getSecurity().isGraphqlMutationsEnabled()).isFalse();
    assertThatThrownBy(() -> GraphQLQueryGuardUtil.assertMutationsAllowed(defaultProps))
        .isInstanceOf(AccessDeniedBusinessException.class);
    assertThatThrownBy(() -> GraphQLQueryGuardUtil.assertIntrospectionAllowed(defaultProps))
        .isInstanceOf(AccessDeniedBusinessException.class);

    final EntityMetadataIntrospectorHelper introspector =
        mock(EntityMetadataIntrospectorHelper.class);
    when(introspector.getAllRegisteredEntities()).thenReturn(Map.of("Product", Product.class));
    final DynamicGraphQLSchemaGeneratorHelper schemaGen =
        new DynamicGraphQLSchemaGeneratorHelper(introspector, null, null, defaultProps);
    assertThat(schemaGen.generateSchemaSdl()).doesNotContain("type Mutation");
  }

  @Test
  @DisplayName("Opt-in mutations emit Mutation SDL and dispatch create/update/delete cleanly")
  public void testOptInMutationsExecuteAndEmitSdl() {
    final ControllerToApiProperties enabled = new ControllerToApiProperties();
    enabled.getSecurity().setGraphqlMutationsEnabled(true);

    final EntityMetadataIntrospectorHelper introspector =
        mock(EntityMetadataIntrospectorHelper.class);
    when(introspector.getAllRegisteredEntities()).thenReturn(Map.of("Product", Product.class));
    when(introspector.resolveEntityClassByName("Product")).thenReturn((Class) Product.class);

    final DynamicGraphQLSchemaGeneratorHelper schemaGen =
        new DynamicGraphQLSchemaGeneratorHelper(introspector, null, null, enabled);
    assertThat(schemaGen.generateSchemaSdl())
        .contains("type Mutation {")
        .contains("createProduct(input: ProductInput!): Product")
        .contains("deleteProduct(id: ID!): Boolean");

    final DynamicEntityCrudService crud = mock(DynamicEntityCrudService.class);
    final GraphQLOperationContextHelper ctx = mock(GraphQLOperationContextHelper.class);
    final DynamicSchemaProjectionHelper proj = mock(DynamicSchemaProjectionHelper.class);
    final EntityCloneSnapshotHelper cloner = mock(EntityCloneSnapshotHelper.class);
    when(ctx.getIntrospectorHelper()).thenReturn(introspector);
    when(ctx.getCrudService()).thenReturn(crud);
    when(ctx.getProjectionHelper()).thenReturn(proj);
    when(proj.getCloneSnapshotHelper()).thenReturn(cloner);
    when(cloner.createDetachedShallowCopy(any())).thenAnswer(inv -> inv.getArgument(0));
    when(crud.create(eq(Product.class), any())).thenReturn(Product.builder().sku("SKU-NEW").build());
    when(crud.update(eq(Product.class), any(), any())).thenReturn(Product.builder().sku("SKU-UPD").build());

    final GraphQLSecurityEnforcementHelper sec =
        new GraphQLSecurityEnforcementHelper(null, null, null);
    final GraphQLMutationExecutionHelper helper =
        new GraphQLMutationExecutionHelper(ctx, sec, enabled);

    assertThat(helper.isMutationOperation("createProduct")).isTrue();
    assertThat(helper.isMutationOperation("listProducts")).isFalse();
    final Product created =
        (Product) helper.executeMutation("createProduct", "input: {\"sku\":\"SKU-NEW\"}", "sku");
    assertThat(created.getSku()).isEqualTo("SKU-NEW");

    final UUID targetId = UUID.randomUUID();
    final Product updated =
        (Product)
            helper.executeMutation(
                "updateProduct", "id: \"" + targetId + "\", input: {\"sku\":\"SKU-UPD\"}", "sku");
    assertThat(updated.getSku()).isEqualTo("SKU-UPD");
    assertThat(helper.executeMutation("deleteProduct", "id: \"" + targetId + "\"", "")).isEqualTo(Boolean.TRUE);
    verify(crud).deleteById(Product.class, targetId);
  }

  @Test
  @DisplayName("Denied unknown GraphQL mutations emit bounded metric label instead of raw opName")
  public void testDeniedMutationUsesBoundedMetricTag() {
    final io.github.natswarchuan.module.metrics.helper.ClusterAndFeatureMetricsHelper metrics =
        mock(io.github.natswarchuan.module.metrics.helper.ClusterAndFeatureMetricsHelper.class);
    final GraphQLOperationContextHelper ctx = mock(GraphQLOperationContextHelper.class);
    final GraphQLSecurityEnforcementHelper sec =
        new GraphQLSecurityEnforcementHelper(null, null, null);
    final ControllerToApiProperties disabled = new ControllerToApiProperties();
    final GraphQLMutationExecutionHelper helper =
        new GraphQLMutationExecutionHelper(ctx, sec, disabled, metrics);

    assertThatThrownBy(() -> helper.executeMutation("probeArbitraryName12345", "", ""))
        .isInstanceOf(AccessDeniedBusinessException.class);
    verify(metrics)
        .recordGraphQLMutation(
            io.github.natswarchuan.module.metrics.constant.MetricConstant.VALUE_UNKNOWN,
            io.github.natswarchuan.module.metrics.constant.MetricConstant.OUTCOME_DENIED);
  }
}
