package io.github.natswarchuan.module.graphql.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.module.graphql.constant.GraphQLConstant;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;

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
public final class DynamicGraphQLSchemaGeneratorHelper {

  private final EntityMetadataIntrospectorHelper introspectorHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;

  /** Backward-compatible constructor for tests without field-level masking. */
  public DynamicGraphQLSchemaGeneratorHelper(
      final EntityMetadataIntrospectorHelper introspectorHelper) {
    this(introspectorHelper, null);
  }

  /** Primary DI constructor stripping {@code @FieldSecurity}-restricted fields from SDL output. */
  public DynamicGraphQLSchemaGeneratorHelper(
      final EntityMetadataIntrospectorHelper introspectorHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this.introspectorHelper = introspectorHelper;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
  }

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

    return sdl.toString();
  }

  /**
   * Appends default framework directives or custom scalar definitions to schema.
   *
   * @param sdl target string builder
   */
  public void appendCustomDirectives(final StringBuilder sdl) {
    sdl.append(CommonConstant.STR_DIRECTIVES_AND_CUSTOM_TYPES_FOR_SPRI);
    sdl.append(CommonConstant.STR_SCALAR_DATE_TIME_N);
    sdl.append(CommonConstant.STR_SCALAR_JSON_N_N);
  }

  /**
   * Appends GraphQL Object Type definition walking full superclass hierarchy (e.g. BaseAuditEntity)
   * while omitting restricted {@code @FieldSecurity} attributes for the active caller.
   */
  public void appendEntityTypeDefinition(final StringBuilder sdl, final Class<?> entityClass) {
    sdl.append(CommonConstant.STR_TYPE).append(entityClass.getSimpleName()).append(CommonConstant.STR_N);
    for (final Field field : resolveVisibleHierarchyFields(entityClass)) {
      final String scalar = mapJavaTypeToGraphQLScalar(field.getType());
      sdl.append(CommonConstant.STR_SYMBOL_16).append(field.getName()).append(CommonConstant.STR_SYMBOL_17).append(scalar).append(CommonConstant.NEW_LINE);
    }
    sdl.append(CommonConstant.STR_N_N);
  }

  /**
   * Appends GraphQL Input Type definition walking full hierarchy and skipping id/audit/restricted fields.
   */
  public void appendInputTypeDefinition(final StringBuilder sdl, final Class<?> entityClass) {
    sdl.append(CommonConstant.STR_INPUT).append(entityClass.getSimpleName()).append(CommonConstant.STR_INPUT_N);
    for (final Field field : resolveVisibleHierarchyFields(entityClass)) {
      if (isAuditOrIdField(field.getName())) {
        continue;
      }
      final String scalar = mapJavaTypeToGraphQLScalar(field.getType());
      sdl.append(CommonConstant.STR_SYMBOL_16).append(field.getName()).append(CommonConstant.STR_SYMBOL_17).append(scalar).append(CommonConstant.NEW_LINE);
    }
    sdl.append(CommonConstant.STR_N_N);
  }

  /** Collects non-static, non-synthetic declared fields across class and superclasses. */
  public List<Field> resolveVisibleHierarchyFields(final Class<?> entityClass) {
    final List<Field> fields = new ArrayList<>();
    Class<?> current = entityClass;
    while (Objects.nonNull(current)) {
      if (Objects.equals(current, Object.class)) {
        break;
      }
      for (final Field field : current.getDeclaredFields()) {
        if (Modifier.isStatic(field.getModifiers())) {
          continue;
        }
        if (field.isSynthetic()) {
          continue;
        }
        if (isFieldHiddenFromCaller(entityClass, field.getName())) {
          continue;
        }
        fields.add(field);
      }
      current = current.getSuperclass();
    }
    return fields;
  }

  /** Returns {@code true} when active field-security masking denies caller visibility. */
  public boolean isFieldHiddenFromCaller(final Class<?> entityClass, final String fieldName) {
    if (Objects.isNull(fieldSecurityMaskingHelper)) {
      return false;
    }
    return !fieldSecurityMaskingHelper.canCallerViewField(entityClass, fieldName);
  }

  /**
   * Checks whether field represents an identifier or system audit attribute.
   *
   * @param fieldName field name
   * @return true if field is id or audit field
   */
  public boolean isAuditOrIdField(final String fieldName) {
    if (Objects.equals(fieldName, CommonConstant.FIELD_ID)) {
      return true;
    }
    if (Objects.equals(fieldName, CommonConstant.FIELD_CREATED_AT)) {
      return true;
    }
    if (Objects.equals(fieldName, CommonConstant.FIELD_UPDATED_AT)) {
      return true;
    }
    return Objects.equals(fieldName, CommonConstant.STR_VERSION);
  }

  /**
   * Appends Root Query definition with getById, list, and count operations for each entity.
   *
   * @param sdl target string builder
   * @param entities collection of entity classes
   */
  public void appendRootQueryDefinition(final StringBuilder sdl, final Collection<Class<?>> entities) {
    sdl.append(CommonConstant.STR_TYPE_QUERY_N);
    for (final Class<?> entityClass : entities) {
      final String entityName = entityClass.getSimpleName();
      sdl.append(CommonConstant.STR_SYMBOL_16).append(GraphQLConstant.PREFIX_QUERY_BY_ID).append(entityName)
          .append(CommonConstant.STR_ID_ID).append(entityName).append(CommonConstant.NEW_LINE);
      sdl.append(CommonConstant.STR_SYMBOL_16).append(GraphQLConstant.PREFIX_QUERY_LIST).append(entityName).append(CommonConstant.PLURAL_S_SUFFIX)
          .append(CommonConstant.STR_FILTER_STRING_PAGE_INT_SIZE_INT_SORT).append(entityName).append(CommonConstant.STR_N_2);
      sdl.append(CommonConstant.STR_SYMBOL_16).append(GraphQLConstant.PREFIX_QUERY_COUNT).append(entityName).append(CommonConstant.PLURAL_S_SUFFIX)
          .append(CommonConstant.STR_FILTER_STRING_INT_N);
    }
    sdl.append(CommonConstant.STR_N_N);
  }

  /**
   * Appends Root Mutation definition with create, update, and delete operations for each entity.
   *
   * @param sdl target string builder
   * @param entities collection of entity classes
   */
  public void appendRootMutationDefinition(final StringBuilder sdl, final Collection<Class<?>> entities) {
    sdl.append(CommonConstant.STR_TYPE_MUTATION_N);
    for (final Class<?> entityClass : entities) {
      final String entityName = entityClass.getSimpleName();
      sdl.append(CommonConstant.STR_CREATE).append(entityName)
          .append(CommonConstant.STR_INPUT_2).append(entityName).append(CommonConstant.STR_INPUT_3).append(entityName).append(CommonConstant.NEW_LINE);
      sdl.append(CommonConstant.STR_UPDATE).append(entityName)
          .append(CommonConstant.STR_ID_ID_INPUT).append(entityName).append(CommonConstant.STR_INPUT_3).append(entityName).append(CommonConstant.NEW_LINE);
      sdl.append(CommonConstant.STR_DELETE).append(entityName)
          .append(CommonConstant.STR_ID_ID_BOOLEAN_N);
    }
    sdl.append(CommonConstant.STR_N_3);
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
      return CommonConstant.STR_DATE_TIME;
    }
    if (Temporal.class.isAssignableFrom(type)) {
      return CommonConstant.STR_DATE_TIME;
    }
    return GraphQLConstant.SCALAR_STRING;
  }
}

