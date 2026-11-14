package io.github.natswarchuan.module.graphql.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.module.graphql.constant.GraphQLConstant;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.temporal.Temporal;
import java.util.Collection;
import java.util.Date;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper component synthesizing GraphQL Schema Definition Language (SDL) dynamically from JPA entities.
 *
 * <p>Produces a standardized schema including Object Types, Input Types, Root Queries, and Mutations
 * for all entities managed by the framework without requiring manual schema maintenance.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class DynamicGraphQLSchemaGeneratorHelper {

  private final EntityMetadataIntrospectorHelper introspectorHelper;

  /**
   * Generates the complete GraphQL Schema Definition Language (SDL) string for all registered entities.
   *
   * @return comprehensive GraphQL SDL string
   */
  public String generateSchemaSdl() {
    final StringBuilder sdl = new StringBuilder();
    final Map<String, Class<?>> entities = introspectorHelper.getAllRegisteredEntities();

    appendCustomDirectives(sdl);
    for (final Class<?> entityClass : entities.values()) {
      appendEntityTypeDefinition(sdl, entityClass);
      appendInputTypeDefinition(sdl, entityClass);
    }
    appendRootQueryDefinition(sdl, entities.values());
    appendRootMutationDefinition(sdl, entities.values());

    return sdl.toString();
  }

  /**
   * Appends default framework directives or custom scalar definitions to schema.
   *
   * @param sdl target string builder
   */
  public void appendCustomDirectives(final StringBuilder sdl) {
    sdl.append("\"\"\"Directives and custom types for Spring-NWVMC Dynamic GraphQL\"\"\"\n");
    sdl.append("scalar DateTime\n");
    sdl.append("scalar JSON\n\n");
  }

  /**
   * Appends GraphQL Object Type definition for a single entity class.
   *
   * @param sdl target string builder
   * @param entityClass target JPA entity class
   */
  public void appendEntityTypeDefinition(final StringBuilder sdl, final Class<?> entityClass) {
    sdl.append("type ").append(entityClass.getSimpleName()).append(" {\n");
    final Field[] fields = entityClass.getDeclaredFields();
    for (final Field field : fields) {
      final String scalar = mapJavaTypeToGraphQLScalar(field.getType());
      sdl.append("  ").append(field.getName()).append(": ").append(scalar).append("\n");
    }
    sdl.append("}\n\n");
  }

  /**
   * Appends GraphQL Input Type definition for creating or updating an entity.
   *
   * @param sdl target string builder
   * @param entityClass target JPA entity class
   */
  public void appendInputTypeDefinition(final StringBuilder sdl, final Class<?> entityClass) {
    sdl.append("input ").append(entityClass.getSimpleName()).append("Input {\n");
    final Field[] fields = entityClass.getDeclaredFields();
    for (final Field field : fields) {
      if (isAuditOrIdField(field.getName())) {
        continue;
      }
      final String scalar = mapJavaTypeToGraphQLScalar(field.getType());
      sdl.append("  ").append(field.getName()).append(": ").append(scalar).append("\n");
    }
    sdl.append("}\n\n");
  }

  /**
   * Checks whether field represents an identifier or system audit attribute.
   *
   * @param fieldName field name
   * @return true if field is id or audit field
   */
  public boolean isAuditOrIdField(final String fieldName) {
    if (Objects.equals(fieldName, "id")) {
      return true;
    }
    if (Objects.equals(fieldName, "createdAt")) {
      return true;
    }
    if (Objects.equals(fieldName, "updatedAt")) {
      return true;
    }
    return Objects.equals(fieldName, "version");
  }

  /**
   * Appends Root Query definition with getById, list, and count operations for each entity.
   *
   * @param sdl target string builder
   * @param entities collection of entity classes
   */
  public void appendRootQueryDefinition(final StringBuilder sdl, final Collection<Class<?>> entities) {
    sdl.append("type Query {\n");
    for (final Class<?> entityClass : entities) {
      final String entityName = entityClass.getSimpleName();
      sdl.append("  ").append(GraphQLConstant.PREFIX_QUERY_BY_ID).append(entityName)
          .append("(id: ID!): ").append(entityName).append("\n");
      sdl.append("  ").append(GraphQLConstant.PREFIX_QUERY_LIST).append(entityName).append("s")
          .append("(filter: String, page: Int, size: Int, sort: String): [").append(entityName).append("]\n");
      sdl.append("  ").append(GraphQLConstant.PREFIX_QUERY_COUNT).append(entityName).append("s")
          .append("(filter: String): Int\n");
    }
    sdl.append("}\n\n");
  }

  /**
   * Appends Root Mutation definition with create, update, and delete operations for each entity.
   *
   * @param sdl target string builder
   * @param entities collection of entity classes
   */
  public void appendRootMutationDefinition(final StringBuilder sdl, final Collection<Class<?>> entities) {
    sdl.append("type Mutation {\n");
    for (final Class<?> entityClass : entities) {
      final String entityName = entityClass.getSimpleName();
      sdl.append("  create").append(entityName)
          .append("(input: ").append(entityName).append("Input!): ").append(entityName).append("\n");
      sdl.append("  update").append(entityName)
          .append("(id: ID!, input: ").append(entityName).append("Input!): ").append(entityName).append("\n");
      sdl.append("  delete").append(entityName)
          .append("(id: ID!): Boolean\n");
    }
    sdl.append("}\n");
  }

  /**
   * Maps a Java class type to its corresponding GraphQL scalar string representation.
   *
   * @param type Java class type
   * @return GraphQL scalar type name
   */
  public String mapJavaTypeToGraphQLScalar(final Class<?> type) {
    if (Objects.equals(type, UUID.class)) {
      return GraphQLConstant.SCALAR_ID;
    }
    if (Objects.equals(type, String.class)) {
      return GraphQLConstant.SCALAR_STRING;
    }
    if (Objects.equals(type, Integer.class)) {
      return GraphQLConstant.SCALAR_INT;
    }
    if (Objects.equals(type, int.class)) {
      return GraphQLConstant.SCALAR_INT;
    }
    if (Objects.equals(type, Long.class)) {
      return GraphQLConstant.SCALAR_INT;
    }
    if (Objects.equals(type, long.class)) {
      return GraphQLConstant.SCALAR_INT;
    }
    if (Objects.equals(type, BigDecimal.class)) {
      return GraphQLConstant.SCALAR_FLOAT;
    }
    if (Objects.equals(type, Double.class)) {
      return GraphQLConstant.SCALAR_FLOAT;
    }
    if (Objects.equals(type, Float.class)) {
      return GraphQLConstant.SCALAR_FLOAT;
    }
    if (Objects.equals(type, Boolean.class)) {
      return GraphQLConstant.SCALAR_BOOLEAN;
    }
    if (Objects.equals(type, boolean.class)) {
      return GraphQLConstant.SCALAR_BOOLEAN;
    }
    if (Date.class.isAssignableFrom(type)) {
      return "DateTime";
    }
    if (Temporal.class.isAssignableFrom(type)) {
      return "DateTime";
    }
    return GraphQLConstant.SCALAR_STRING;
  }
}

