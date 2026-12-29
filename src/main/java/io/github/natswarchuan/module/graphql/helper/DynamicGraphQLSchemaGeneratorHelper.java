package io.github.natswarchuan.module.graphql.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.config.properties.ControllerToApiProperties;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.core.helper.EntityMetadataIntrospectorHelper;
import io.github.natswarchuan.exception.BaseBusinessException;
import io.github.natswarchuan.module.graphql.constant.GraphQLConstant;
import io.github.natswarchuan.module.graphql.util.GraphQLQueryGuardUtil;
import io.github.natswarchuan.module.security.helper.EntitySecurityEvaluatorHelper;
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
 * Helper synthesizing GraphQL Schema Definition Language (SDL) dynamically from JPA entities.
 *
 * @author NatswarChuan
 * @version 0.1.7
 * @since 2026-11-07
 */
@Slf4j
@AutoComponent
public final class DynamicGraphQLSchemaGeneratorHelper {

  private final EntityMetadataIntrospectorHelper introspectorHelper;
  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;
  private final EntitySecurityEvaluatorHelper entitySecurityEvaluatorHelper;
  private final ControllerToApiProperties frameworkProperties;

  /** Backward-compatible constructor for tests without field-level masking. */
  public DynamicGraphQLSchemaGeneratorHelper(
      final EntityMetadataIntrospectorHelper introspectorHelper) {
    this(introspectorHelper, null, null, null);
  }

  /** Backward-compatible 2-arg constructor stripping restricted fields from SDL output. */
  public DynamicGraphQLSchemaGeneratorHelper(
      final EntityMetadataIntrospectorHelper introspectorHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper) {
    this(introspectorHelper, fieldSecurityMaskingHelper, null, null);
  }

  /** Backward-compatible 3-arg constructor hiding unauthorized entities and restricted fields. */
  public DynamicGraphQLSchemaGeneratorHelper(
      final EntityMetadataIntrospectorHelper introspectorHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper,
      final EntitySecurityEvaluatorHelper entitySecurityEvaluatorHelper) {
    this(introspectorHelper, fieldSecurityMaskingHelper, entitySecurityEvaluatorHelper, null);
  }

  /** Primary DI constructor hiding unauthorized entities and gating optional Mutation SDL. */
  public DynamicGraphQLSchemaGeneratorHelper(
      final EntityMetadataIntrospectorHelper introspectorHelper,
      final FieldSecurityMaskingHelper fieldSecurityMaskingHelper,
      final EntitySecurityEvaluatorHelper entitySecurityEvaluatorHelper,
      final ControllerToApiProperties frameworkProperties) {
    this.introspectorHelper = introspectorHelper;
    this.fieldSecurityMaskingHelper = fieldSecurityMaskingHelper;
    this.entitySecurityEvaluatorHelper = entitySecurityEvaluatorHelper;
    this.frameworkProperties = frameworkProperties;
  }

  /** Generates complete GraphQL SDL string for entities readable by the active caller. */
  public String generateSchemaSdl() {
    final StringBuilder sdl = new StringBuilder();
    final List<Class<?>> visibleEntities =
        collectAuthorizedEntities(introspectorHelper.getAllRegisteredEntities());
    appendCustomDirectives(sdl);
    for (final Class<?> entityClass : visibleEntities) {
      appendEntityTypeDefinition(sdl, entityClass);
      appendInputTypeDefinition(sdl, entityClass);
    }
    appendRootQueryDefinition(sdl, visibleEntities);
    if (GraphQLQueryGuardUtil.isMutationsEnabled(this.frameworkProperties)) {
      appendRootMutationDefinition(sdl, visibleEntities);
    }
    return sdl.toString();
  }

  /** Appends opt-in Root Mutation SDL ({@code create*}, {@code update*}, {@code delete*}). */
  public void appendRootMutationDefinition(
      final StringBuilder sdl, final Collection<Class<?>> entities) {
    sdl.append(GraphQLConstant.SDL_MUTATION_OPEN);
    for (final Class<?> entityClass : entities) {
      final String name = entityClass.getSimpleName();
      sdl.append(GraphQLConstant.SDL_INDENT).append(GraphQLConstant.PREFIX_MUTATION_CREATE)
          .append(name).append(GraphQLConstant.SDL_MUTATION_CREATE_INPUT).append(name)
          .append(GraphQLConstant.SDL_MUTATION_INPUT_SUFFIX).append(name)
          .append(CommonConstant.NEW_LINE);
      sdl.append(GraphQLConstant.SDL_INDENT).append(GraphQLConstant.PREFIX_MUTATION_UPDATE)
          .append(name).append(GraphQLConstant.SDL_MUTATION_UPDATE_INPUT).append(name)
          .append(GraphQLConstant.SDL_MUTATION_INPUT_SUFFIX).append(name)
          .append(CommonConstant.NEW_LINE);
      sdl.append(GraphQLConstant.SDL_INDENT).append(GraphQLConstant.PREFIX_MUTATION_DELETE)
          .append(name).append(GraphQLConstant.SDL_MUTATION_DELETE_SIGNATURE);
    }
    sdl.append(GraphQLConstant.SDL_MUTATION_CLOSE);
  }

  /** Filters registered entities keeping only types readable by the active caller. */
  public List<Class<?>> collectAuthorizedEntities(final Map<String, Class<?>> entities) {
    final List<Class<?>> visible = new ArrayList<>();
    for (final Class<?> entityClass : entities.values()) {
      if (isEntityVisibleToCaller(entityClass)) {
        visible.add(entityClass);
      }
    }
    return visible;
  }

  /** Evaluates entity-level read access safely, returning {@code false} when denied. */
  public boolean isEntityVisibleToCaller(final Class<?> entityClass) {
    if (Objects.isNull(entitySecurityEvaluatorHelper)) {
      return true;
    }
    try {
      entitySecurityEvaluatorHelper.evaluateSecurity(entityClass, CommonConstant.METHOD_GET_ALL);
      return true;
    } catch (final BaseBusinessException denied) {
      return false;
    }
  }

  /** Appends default framework directives and custom scalar definitions to schema. */
  public void appendCustomDirectives(final StringBuilder sdl) {
    sdl.append(CommonConstant.STR_DIRECTIVES_AND_CUSTOM_TYPES_FOR_SPRI);
    sdl.append(CommonConstant.STR_SCALAR_DATE_TIME_N);
    sdl.append(CommonConstant.STR_SCALAR_JSON_N_N);
  }

  /** Appends GraphQL Object Type definition omitting restricted {@code @FieldSecurity} fields. */
  public void appendEntityTypeDefinition(final StringBuilder sdl, final Class<?> entityClass) {
    sdl.append(CommonConstant.STR_TYPE).append(entityClass.getSimpleName()).append(CommonConstant.STR_N);
    for (final Field field : resolveVisibleHierarchyFields(entityClass)) {
      final String scalar = mapJavaTypeToGraphQLScalar(field.getType());
      sdl.append(CommonConstant.STR_SYMBOL_16).append(field.getName())
          .append(CommonConstant.STR_SYMBOL_17).append(scalar).append(CommonConstant.NEW_LINE);
    }
    sdl.append(CommonConstant.STR_N_N);
  }

  /** Appends GraphQL Input Type definition skipping id, audit, and restricted fields. */
  public void appendInputTypeDefinition(final StringBuilder sdl, final Class<?> entityClass) {
    sdl.append(CommonConstant.STR_INPUT).append(entityClass.getSimpleName()).append(CommonConstant.STR_INPUT_N);
    for (final Field field : resolveVisibleHierarchyFields(entityClass)) {
      if (isAuditOrIdField(field.getName())) {
        continue;
      }
      final String scalar = mapJavaTypeToGraphQLScalar(field.getType());
      sdl.append(CommonConstant.STR_SYMBOL_16).append(field.getName())
          .append(CommonConstant.STR_SYMBOL_17).append(scalar).append(CommonConstant.NEW_LINE);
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

  /** Checks whether field represents an identifier or system audit attribute. */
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

  /** Appends Root Query definition with getById, list, and count operations for each entity. */
  public void appendRootQueryDefinition(
      final StringBuilder sdl, final Collection<Class<?>> entities) {
    sdl.append(CommonConstant.STR_TYPE_QUERY_N);
    for (final Class<?> entityClass : entities) {
      final String entityName = entityClass.getSimpleName();
      sdl.append(CommonConstant.STR_SYMBOL_16).append(GraphQLConstant.PREFIX_QUERY_BY_ID)
          .append(entityName).append(CommonConstant.STR_ID_ID).append(entityName)
          .append(CommonConstant.NEW_LINE);
      sdl.append(CommonConstant.STR_SYMBOL_16).append(GraphQLConstant.PREFIX_QUERY_LIST)
          .append(entityName).append(CommonConstant.PLURAL_S_SUFFIX)
          .append(CommonConstant.STR_FILTER_STRING_PAGE_INT_SIZE_INT_SORT).append(entityName)
          .append(CommonConstant.STR_N_2);
      sdl.append(CommonConstant.STR_SYMBOL_16).append(GraphQLConstant.PREFIX_QUERY_COUNT)
          .append(entityName).append(CommonConstant.PLURAL_S_SUFFIX)
          .append(CommonConstant.STR_FILTER_STRING_INT_N);
    }
    sdl.append(CommonConstant.STR_N_N);
  }

  /** Maps a Java class type to its corresponding GraphQL scalar string representation. */
  public String mapJavaTypeToGraphQLScalar(final Class<?> type) {
    if (Objects.equals(type, UUID.class)) {
      return GraphQLConstant.SCALAR_ID;
    }
    if (Objects.equals(type, String.class)) {
      return GraphQLConstant.SCALAR_STRING;
    }
    final String numericScalar = mapNumericJavaType(type);
    if (Objects.nonNull(numericScalar)) {
      return numericScalar;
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

  /** Maps Java integer and floating-point types to GraphQL Int/Float scalars or {@code null}. */
  public String mapNumericJavaType(final Class<?> type) {
    if (Objects.equals(type, Integer.class)) { return GraphQLConstant.SCALAR_INT; }
    if (Objects.equals(type, int.class)) { return GraphQLConstant.SCALAR_INT; }
    if (Objects.equals(type, Long.class)) { return GraphQLConstant.SCALAR_INT; }
    if (Objects.equals(type, long.class)) { return GraphQLConstant.SCALAR_INT; }
    if (Objects.equals(type, BigDecimal.class)) { return GraphQLConstant.SCALAR_FLOAT; }
    if (Objects.equals(type, Double.class)) { return GraphQLConstant.SCALAR_FLOAT; }
    if (Objects.equals(type, double.class)) { return GraphQLConstant.SCALAR_FLOAT; }
    if (Objects.equals(type, Float.class)) { return GraphQLConstant.SCALAR_FLOAT; }
    if (Objects.equals(type, float.class)) { return GraphQLConstant.SCALAR_FLOAT; }
    return null;
  }
}
