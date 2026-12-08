package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.FilterOperatorConstant;
import io.github.natswarchuan.common.constant.LogConstant;
import io.github.natswarchuan.common.util.NamingConventionUtil;
import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.RelationshipMetadataDto;
import io.github.natswarchuan.exception.EntityResolutionException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.metamodel.Attribute;
import jakarta.persistence.metamodel.EntityType;
import jakarta.persistence.metamodel.Metamodel;
import jakarta.persistence.metamodel.PluralAttribute;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.github.natswarchuan.core.annotation.AutoComponent;

/**
 * Helper introspecting JPA entity and relationship metamodels.
 *
 * <p>Analyzes entity structures, scalar fields, and associations ({@code @ManyToOne},
 * {@code @OneToMany}, {@code @OneToOne}, {@code @ManyToMany}) to facilitate dynamic queries.
 *
 * @author NatswarChuan
 */
@Slf4j
@AutoComponent
@RequiredArgsConstructor
public final class EntityMetadataIntrospectorHelper {

  private final EntityManager entityManager;
  private final Map<String, EntityMetadataDto> metadataCache = new ConcurrentHashMap<>();
  private final AtomicReference<Map<String, Class<?>>> registeredEntitiesCache =
      new AtomicReference<>();

  /**
   * Resolves the JPA entity class matching a controller interface name or entity simple name.
   *
   * @param <T> the entity class type
   * @param controllerOrEntityName the controller simple name (e.g. {@code ProductController}) or entity name
   * @return the resolved entity {@link Class}
   * @throws EntityResolutionException if no matching entity is found in the JPA Metamodel
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <T> Class<T> resolveEntityClassByName(final String controllerOrEntityName) {
    Objects.requireNonNull(controllerOrEntityName);
    log.info(
        LogConstant.START_METHOD_WITH_PARAM,
        LogConstant.OP_RESOLVE_ENTITY_CLASS,
        controllerOrEntityName
    );

    final String targetBaseName = NamingConventionUtil.extractEntityBaseName(
        NamingConventionUtil.normalizeEntitySimpleName(controllerOrEntityName)
    );
    final Metamodel metamodel = entityManager.getMetamodel();
    final Set<EntityType<?>> entities = metamodel.getEntities();

    for (final EntityType<?> entityType : entities) {
      final Class<?> javaType = entityType.getJavaType();
      if (isMatchingEntityName(javaType, targetBaseName)) {
        log.info(
            LogConstant.FINISH_METHOD_WITH_RESULT,
            LogConstant.OP_RESOLVE_ENTITY_CLASS,
            javaType.getName()
        );
        return (Class<T>) javaType;
      }
    }
    final List<String> discoveredNames =
        entities.stream()
            .map(entityType -> entityType.getJavaType().getSimpleName())
            .sorted()
            .toList();
    throw new EntityResolutionException(controllerOrEntityName, discoveredNames);
  }

  /**
   * Checks whether an entity class matches the base name extracted from a controller name.
   *
   * @param javaType the entity class in Metamodel
   * @param targetBaseName the base name to match
   * @return {@code true} if names match
   */
  public boolean isMatchingEntityName(final Class<?> javaType, final String targetBaseName) {
    if (Objects.isNull(javaType)) {
      return false;
    }
    final String normalizedEntityName = NamingConventionUtil.normalizeEntitySimpleName(
        javaType.getSimpleName()
    );
    return normalizedEntityName.equalsIgnoreCase(targetBaseName);
  }

  /**
   * Retrieves all registered JPA entity classes using a lazily initialized unmodifiable snapshot
   * cache to eliminate per-call metamodel traversal and map allocations.
   *
   * @return unmodifiable map of entity simple name to class
   */
  public Map<String, Class<?>> getAllRegisteredEntities() {
    final Map<String, Class<?>> cached = registeredEntitiesCache.get();
    if (Objects.nonNull(cached)) {
      return cached;
    }
    final Map<String, Class<?>> entityMap = new java.util.LinkedHashMap<>();
    final Set<EntityType<?>> entities = entityManager.getMetamodel().getEntities();
    for (final EntityType<?> entityType : entities) {
      final Class<?> javaType = entityType.getJavaType();
      if (Objects.nonNull(javaType)) {
        entityMap.put(javaType.getSimpleName(), javaType);
      }
    }
    final Map<String, Class<?>> immutableMap = Collections.unmodifiableMap(entityMap);
    registeredEntitiesCache.compareAndSet(null, immutableMap);
    return immutableMap;
  }

  /**
   * Extracts and caches complete structural and relationship metadata for an entity class.
   *
   * @param entityClass the entity class to inspect
   * @return the {@link EntityMetadataDto} containing fields and relationships
   */
  public EntityMetadataDto extractEntityMetadata(final Class<?> entityClass) {
    Objects.requireNonNull(entityClass);
    final EntityMetadataDto cached = metadataCache.get(entityClass.getName());
    if (Objects.nonNull(cached)) {
      return cached;
    }
    log.info(
        LogConstant.START_METHOD_WITH_PARAM,
        LogConstant.OP_EXTRACT_ENTITY_METADATA,
        entityClass.getSimpleName()
    );

    final EntityType<?> entityType = entityManager.getMetamodel().entity(entityClass);
    final List<String> basicFields = new ArrayList<>();
    final List<String> singularRelations = new ArrayList<>();
    final List<String> collectionRelations = new ArrayList<>();
    final List<RelationshipMetadataDto> relationships = new ArrayList<>();

    for (final Attribute<?, ?> attribute : entityType.getAttributes()) {
      collectFieldOrSingularRelation(attribute, basicFields, singularRelations);
      collectRelationshipMetadataIfAssociation(attribute, collectionRelations, relationships);
    }

    final EntityMetadataDto metadata = EntityMetadataDto.builder()
        .entityName(entityType.getName())
        .endpointBasePath(NamingConventionUtil.buildRestEndpointPath(entityClass.getSimpleName()))
        .idFieldName(CommonConstant.FIELD_ID)
        .basicFields(basicFields)
        .singularEagerRelations(singularRelations)
        .collectionEagerRelations(collectionRelations)
        .relationships(relationships)
        .supportedOperators(buildSupportedOperatorsList())
        .build();

    metadataCache.put(entityClass.getName(), metadata);
    log.info(
        LogConstant.FINISH_METHOD_WITH_RESULT,
        LogConstant.OP_EXTRACT_ENTITY_METADATA,
        metadata.getEntityName()
    );
    return metadata;
  }

  /**
   * Classifies an entity attribute as a scalar field or singular association for eager fetching.
   *
   * @param attribute the JPA attribute
   * @param basicFields accumulating list of basic fields
   * @param singularRelations accumulating list of singular associations for eager fetching
   */
  public void collectFieldOrSingularRelation(
      final Attribute<?, ?> attribute,
      final List<String> basicFields,
      final List<String> singularRelations) {
    if (!attribute.isAssociation()) {
      basicFields.add(attribute.getName());
      return;
    }
    if (!attribute.isCollection()) {
      singularRelations.add(attribute.getName());
    }
  }

  /**
   * Collects relationship metadata and collection attributes if the attribute is an association.
   *
   * @param attribute the JPA attribute
   * @param collectionRelations accumulating list of collection association names
   * @param relationships accumulating list of relationship metadata descriptors
   */
  public void collectRelationshipMetadataIfAssociation(
      final Attribute<?, ?> attribute,
      final List<String> collectionRelations,
      final List<RelationshipMetadataDto> relationships) {
    if (!attribute.isAssociation()) {
      return;
    }
    if (attribute.isCollection()) {
      collectionRelations.add(attribute.getName());
    }
    relationships.add(buildRelationshipMetadata(attribute));
  }

  /**
   * Constructs a {@link RelationshipMetadataDto} object for a JPA relationship attribute.
   *
   * @param attribute the relationship attribute
   * @return the {@link RelationshipMetadataDto} descriptor
   */
  public RelationshipMetadataDto buildRelationshipMetadata(final Attribute<?, ?> attribute) {
    final Class<?> targetType = resolveAssociationTargetType(attribute);
    final List<String> targetFields = extractBasicFieldNamesForTarget(targetType);

    return RelationshipMetadataDto.builder()
        .attributeName(attribute.getName())
        .targetEntityName(targetType.getSimpleName())
        .associationType(attribute.getPersistentAttributeType().name())
        .collectionAssociation(attribute.isCollection())
        .filterableTargetFields(targetFields)
        .build();
  }

  /**
   * Resolves the target Java class of an association attribute.
   *
   * @param <T> the target entity type
   * @param attribute the JPA relationship attribute
   * @return the target entity class
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public <T> Class<T> resolveAssociationTargetType(final Attribute<?, ?> attribute) {
    if (attribute instanceof PluralAttribute<?, ?, ?> pluralAttribute) {
      return (Class<T>) pluralAttribute.getElementType().getJavaType();
    }
    return (Class<T>) attribute.getJavaType();
  }

  /**
   * Extracts scalar field names from the target entity class in a relationship.
   *
   * @param targetClass the target entity class
   * @return the list of scalar field names
   */
  public List<String> extractBasicFieldNamesForTarget(final Class<?> targetClass) {
    final List<String> fieldNames = new ArrayList<>();
    try {
      final EntityType<?> targetEntity = entityManager.getMetamodel().entity(targetClass);
      for (final Attribute<?, ?> attr : targetEntity.getAttributes()) {
        if (!attr.isAssociation()) {
          fieldNames.add(attr.getName());
        }
      }
    } catch (final IllegalArgumentException ex) {
      log.debug(LogConstant.LOG_VALIDATION_ERROR, ex.getMessage(), ex);
      return fieldNames;
    }
    return fieldNames;
  }

  /**
   * Returns the list of all supported dynamic filter operators.
   *
   * @return the list of operator codes
   */
  public List<String> buildSupportedOperatorsList() {
    return List.of(
        FilterOperatorConstant.OP_EQ,
        FilterOperatorConstant.OP_NE,
        FilterOperatorConstant.OP_LIKE,
        FilterOperatorConstant.OP_GT,
        FilterOperatorConstant.OP_GTE,
        FilterOperatorConstant.OP_LT,
        FilterOperatorConstant.OP_LTE,
        FilterOperatorConstant.OP_IN,
        FilterOperatorConstant.OP_NOT_IN,
        FilterOperatorConstant.OP_BETWEEN,
        FilterOperatorConstant.OP_NULL,
        FilterOperatorConstant.OP_STARTS_WITH,
        FilterOperatorConstant.OP_ENDS_WITH
    );
  }
}
