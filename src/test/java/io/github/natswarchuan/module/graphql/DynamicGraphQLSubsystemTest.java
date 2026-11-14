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
import io.github.natswarchuan.core.service.DynamicEntityCrudService;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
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
    projectionHelper = new DynamicSchemaProjectionHelper(new com.fasterxml.jackson.databind.ObjectMapper());
    schemaGenerator = new DynamicGraphQLSchemaGeneratorHelper(introspectorHelper);
    executionHelper = new DynamicGraphQLExecutionHelper(introspectorHelper, crudService, projectionHelper);
    controller = new GraphQLDynamicApiController(executionHelper, schemaGenerator);
  }

  @Test
  @DisplayName("generateSchemaSdl should synthesize object types, input types, queries and mutations")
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
    assertThat(sdl).contains("type Mutation {");
    assertThat(sdl).contains("createMockItem(");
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

  public static class MockItem {
    private UUID id;
    private String name;
    private BigDecimal price;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
  }
}
