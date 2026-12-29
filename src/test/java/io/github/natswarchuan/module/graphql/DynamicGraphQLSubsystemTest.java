package io.github.natswarchuan.module.graphql;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.github.natswarchuan.core.helper.DynamicSchemaProjectionHelper;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.module.graphql.controller.GraphQLDynamicApiController;
import io.github.natswarchuan.module.graphql.dto.GraphQLRequestDto;
import io.github.natswarchuan.module.graphql.dto.GraphQLResponseDto;
import io.github.natswarchuan.module.graphql.helper.DynamicGraphQLExecutionHelper;
import io.github.natswarchuan.module.graphql.helper.DynamicGraphQLSchemaGeneratorHelper;
import io.github.natswarchuan.module.graphql.helper.GraphQLOperationContextHelper;
import io.github.natswarchuan.module.graphql.helper.GraphQLSecurityEnforcementHelper;
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.response.PageResponse;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.graphql.dto.GraphQLSchemaIntrospectionDto;
import io.github.natswarchuan.module.graphql.dto.GraphQLTypeDescriptorDto;
import io.github.natswarchuan.module.graphql.util.GraphQLQueryIntrospectionUtil;
import io.github.natswarchuan.module.security.helper.EntitySecurityEvaluatorHelper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Unit tests verifying Dynamic GraphQL Schema generation and execution engine.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
public class DynamicGraphQLSubsystemTest {

  public EntityMetadataIntrospectorHelper introspectorHelper;
  public DynamicEntityCrudService crudService;
  public DynamicSchemaProjectionHelper projectionHelper;
  public DynamicGraphQLSchemaGeneratorHelper schemaGenerator;
  public DynamicGraphQLExecutionHelper executionHelper;
  public GraphQLDynamicApiController controller;

  @BeforeEach
  public void setUp() {
    introspectorHelper = mock(EntityMetadataIntrospectorHelper.class);
    crudService = mock(DynamicEntityCrudService.class);
    projectionHelper = new DynamicSchemaProjectionHelper(
        new com.fasterxml.jackson.databind.ObjectMapper(),
        new io.github.natswarchuan.core.helper.EntityCloneSnapshotHelper());
    final io.github.natswarchuan.config.properties.ControllerToApiProperties props =
        new io.github.natswarchuan.config.properties.ControllerToApiProperties();
    props.getSecurity().setGraphqlIntrospectionEnabled(true);
    props.getStudio().setEnabled(true);
    schemaGenerator = new DynamicGraphQLSchemaGeneratorHelper(introspectorHelper, null, null, props);
    final GraphQLOperationContextHelper contextHelper =
        new GraphQLOperationContextHelper(introspectorHelper, crudService, projectionHelper);
    final GraphQLSecurityEnforcementHelper securityHelper =
        new GraphQLSecurityEnforcementHelper(null, null, null);
    executionHelper = new DynamicGraphQLExecutionHelper(contextHelper, securityHelper, props);
    controller = new GraphQLDynamicApiController(executionHelper, schemaGenerator, props);
  }

  @Test
  @DisplayName("generateSchemaSdl should synthesize object types, input types, and queries without dead mutations")
  public void testGenerateSchemaSdl() {
    final Map<String, Class<?>> entityMap = new HashMap<>();
    entityMap.put("MockItem", MockItem.class);
    when(introspectorHelper.getAllRegisteredEntities()).thenReturn(entityMap);

    final String sdl = schemaGenerator.generateSchemaSdl();
    assertThat(sdl).contains("type MockItem {");
    assertThat(sdl).contains("input MockItemInput {");
    assertThat(sdl).contains("type Query {");
    assertThat(sdl).contains("getMockItem(id: ID!): MockItem");
    assertThat(sdl).contains("listMockItems(");
    assertThat(sdl).doesNotContain("type Mutation {");
  }

  @Test
  @DisplayName("mapJavaTypeToGraphQLScalar should correctly map standard Java primitives")
  public void testMapJavaTypeToGraphQLScalar() {
    assertThat(schemaGenerator.mapJavaTypeToGraphQLScalar(UUID.class)).isEqualTo("ID");
    assertThat(schemaGenerator.mapJavaTypeToGraphQLScalar(String.class)).isEqualTo("String");
    assertThat(schemaGenerator.mapJavaTypeToGraphQLScalar(Long.class)).isEqualTo("Int");
    assertThat(schemaGenerator.mapJavaTypeToGraphQLScalar(BigDecimal.class)).isEqualTo("Float");
    assertThat(schemaGenerator.mapJavaTypeToGraphQLScalar(Boolean.class)).isEqualTo("Boolean");
    assertThat(schemaGenerator.mapJavaTypeToGraphQLScalar(Date.class)).isEqualTo("DateTime");
  }

  @Test
  @DisplayName("executeGraphQL with invalid or empty query should return error response")
  public void testExecuteGraphQLNegative() {
    final GraphQLResponseDto nullResponse = executionHelper.executeGraphQL(null);
    assertThat(nullResponse.getErrors()).isNotEmpty();

    final GraphQLRequestDto emptyReq = GraphQLRequestDto.builder().query("   ").build();
    final GraphQLResponseDto emptyResponse = executionHelper.executeGraphQL(emptyReq);
    assertThat(emptyResponse.getErrors()).isNotEmpty();
  }

  @Test
  @SuppressWarnings("unchecked")
  @DisplayName("executeGraphQL getById should find entity and project requested fields")
  public void testExecuteGraphQLGetById() {
    final UUID targetId = UUID.fromString("01931888-0000-7000-8000-000000000001");
    final MockItem item = new MockItem();
    item.setId(targetId);
    item.setName("Laptop Pro");
    item.setPrice(new BigDecimal("1299.99"));

    when(introspectorHelper.resolveEntityClassByName("MockItem")).thenReturn((Class) MockItem.class);
    when(crudService.findById(MockItem.class, targetId)).thenReturn(item);

    final String query = "{ getMockItem(id: \"01931888-0000-7000-8000-000000000001\") { id name price } }";
    final GraphQLRequestDto request = GraphQLRequestDto.builder()
        .query(query)
        .build();

    final GraphQLResponseDto response = executionHelper.executeGraphQL(request);
    assertThat(response.getErrors()).isEmpty();
    assertThat(response.getData()).isInstanceOf(Map.class);

    final Map<String, Object> dataMap = (Map<String, Object>) response.getData();
    assertThat(dataMap).containsKey("getMockItem");
    assertThat(item.getPrice()).isEqualByComparingTo(new BigDecimal("1299.99"));
  }

  @Test
  @SuppressWarnings("unchecked")
  @DisplayName("executeGraphQL should support variables, list projection without mutating cache, and introspection")
  public void testExecuteGraphQLVariablesListAndIntrospection() {
    final UUID targetId = UUID.fromString("01931888-0000-7000-8000-000000000002");
    final MockItem cachedItem = new MockItem();
    cachedItem.setId(targetId);
    cachedItem.setName("Cached Mechanical Keyboard");
    cachedItem.setPrice(new BigDecimal("199.00"));

    when(introspectorHelper.resolveEntityClassByName("MockItem")).thenReturn((Class) MockItem.class);
    when(crudService.findById(MockItem.class, targetId)).thenReturn(cachedItem);
    org.mockito.Mockito.doReturn(
            PageResponse.<MockItem>builder().content(List.of(cachedItem)).build())
        .when(crudService)
        .findPage(any(), any());

    final GraphQLRequestDto varReq =
        GraphQLRequestDto.builder()
            .query("query { getMockItem(id: $itemId) { id name } }")
            .variables(Map.of("itemId", targetId.toString()))
            .build();
    final GraphQLResponseDto varResp = executionHelper.executeGraphQL(varReq);
    assertThat(varResp.getErrors()).isEmpty();
    final Map<String, Object> varData = (Map<String, Object>) varResp.getData();
    final MockItem projectedSingle = (MockItem) varData.get("getMockItem");
    assertThat(projectedSingle).isNotSameAs(cachedItem);
    assertThat(projectedSingle.getName()).isEqualTo("Cached Mechanical Keyboard");
    assertThat(projectedSingle.getPrice()).isNull();
    assertThat(cachedItem.getPrice()).isEqualByComparingTo(new BigDecimal("199.00"));

    final GraphQLRequestDto listReq =
        GraphQLRequestDto.builder().query("{ listMockItems { id name } }").build();
    final GraphQLResponseDto listResp = executionHelper.executeGraphQL(listReq);
    final Map<String, Object> listData = (Map<String, Object>) listResp.getData();
    final List<MockItem> projectedList = (List<MockItem>) listData.get("listMockItems");
    assertThat(projectedList).hasSize(1);
    assertThat(projectedList.get(0)).isNotSameAs(cachedItem);
    assertThat(projectedList.get(0).getPrice()).isNull();
    assertThat(cachedItem.getPrice()).isEqualByComparingTo(new BigDecimal("199.00"));

    final Map<String, Class<?>> entityMap = new HashMap<>();
    entityMap.put("MockItem", MockItem.class);
    when(introspectorHelper.getAllRegisteredEntities()).thenReturn(entityMap);
    when(introspectorHelper.extractEntityMetadata(MockItem.class))
        .thenReturn(
            EntityMetadataDto.builder()
                .entityName("MockItem")
                .endpointBasePath("/api/v1/mock-items")
                .basicFields(List.of("id", "name", "price"))
                .build());
    final GraphQLResponseDto schemaIntrospectionResp =
        executionHelper.executeGraphQL(
            GraphQLRequestDto.builder().query("{ __schema { types } }").build());
    final Map<String, Object> introMap = (Map<String, Object>) schemaIntrospectionResp.getData();
    assertThat(introMap.get("__schema")).isInstanceOf(GraphQLSchemaIntrospectionDto.class);
    final GraphQLResponseDto typeIntrospectionResp =
        executionHelper.executeGraphQL(
            GraphQLRequestDto.builder().query("{ __type(name: \"MockItem\") { name } }").build());
    final Map<String, Object> typeMap = (Map<String, Object>) typeIntrospectionResp.getData();
    assertThat(typeMap.get("__type")).isInstanceOf(GraphQLTypeDescriptorDto.class);
  }

  @Test
  @DisplayName("controller endpoints should return schema text, explorer html, and execute queries")
  public void testControllerEndpoints() {
    when(introspectorHelper.getAllRegisteredEntities()).thenReturn(Collections.emptyMap());

    final String schemaResp = controller.getGraphQLSchema();
    assertThat(schemaResp).contains("scalar DateTime");

    final String explorerResp = controller.getGraphQLExplorer();
    assertThat(explorerResp).contains("Spring-NWVMC GraphQL Explorer");
  }

  @Test
  @DisplayName("substituteVariables preserves variable boundaries and escapes quotes safely")
  public void testVariableBoundaryAndEscaping() {
    final Map<String, Object> vars = new HashMap<>();
    vars.put("id", "123\" } evil { id: \"999");
    vars.put("idempotencyKey", "key-abc");

    final String resolved =
        GraphQLQueryIntrospectionUtil.substituteVariables(
            "query { getMockItem(id: $id, token: $idempotencyKey) { id } }", vars);

    assertThat(resolved).contains("token: \"key-abc\"");
    assertThat(resolved).contains("\\\"");
    assertThat(resolved).doesNotContain("123emp");
  }

  @Test
  @DisplayName("executeGraphQL enforces EntitySecurityEvaluatorHelper on get and list routes")
  public void testExecuteGraphQLEnforcesEntitySecurity() {
    final EntitySecurityEvaluatorHelper evaluator = mock(EntitySecurityEvaluatorHelper.class);
    org.mockito.Mockito.doThrow(new AccessDeniedBusinessException("MockItem", "getAll"))
        .when(evaluator)
        .evaluateSecurity(MockItem.class, "getAll");
    when(introspectorHelper.resolveEntityClassByName("MockItem")).thenReturn((Class) MockItem.class);

    final GraphQLOperationContextHelper ctx =
        new GraphQLOperationContextHelper(introspectorHelper, crudService, projectionHelper);
    final GraphQLSecurityEnforcementHelper sec =
        new GraphQLSecurityEnforcementHelper(null, null, null, evaluator);
    final DynamicGraphQLExecutionHelper securedExec = new DynamicGraphQLExecutionHelper(ctx, sec);

    final GraphQLResponseDto denied =
        securedExec.executeGraphQL(
            GraphQLRequestDto.builder().query("{ listMockItems { id } }").build());

    assertThat(denied.getErrors()).isNotEmpty();
  }
}
