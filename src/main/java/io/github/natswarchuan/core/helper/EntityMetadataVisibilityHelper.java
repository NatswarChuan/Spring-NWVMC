package io.github.natswarchuan.core.helper;

import io.github.natswarchuan.common.dto.EntityMetadataDto;
import io.github.natswarchuan.common.dto.RelationshipMetadataDto;
import io.github.natswarchuan.core.annotation.AutoComponent;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;

/**
 * Helper filtering cached {@link EntityMetadataDto} descriptors per caller according to active
 * {@code @FieldSecurity}, {@code @HumanPolicy}, and DB-RBAC field-visibility policies so metadata
 * caches never leak restricted fields across callers with different privileges.
 *
 * @author NatswarChuan
 * @version 0.1.4
 * @since 2026-12-21
 */
@AutoComponent
@RequiredArgsConstructor
public final class EntityMetadataVisibilityHelper {

  private final FieldSecurityMaskingHelper fieldSecurityMaskingHelper;
  private final EntityMetadataIntrospectorHelper metadataIntrospectorHelper;

  /**
   * Returns a caller-scoped copy of {@code metadata} with restricted fields and target fields
   * stripped cleanly without mutating the cached structural snapshot.
   *
   * @param entityClass target entity class
   * @param metadata full cached structural metadata
   * @return filtered {@link EntityMetadataDto} for the active caller
   */
  public EntityMetadataDto filterMetadataForCaller(
      final Class<?> entityClass, final EntityMetadataDto metadata) {
    if (Objects.isNull(metadata)) {
      return null;
    }
    if (Objects.isNull(fieldSecurityMaskingHelper)) {
      return metadata;
    }
    return metadata.toBuilder()
        .basicFields(filterVisibleFieldNames(entityClass, metadata.getBasicFields()))
        .singularEagerRelations(
            filterVisibleFieldNames(entityClass, metadata.getSingularEagerRelations()))
        .collectionEagerRelations(
            filterVisibleFieldNames(entityClass, metadata.getCollectionEagerRelations()))
        .relationships(filterVisibleRelationships(entityClass, metadata.getRelationships()))
        .build();
  }

  /**
   * Filters a list of attribute names to those readable by the active caller on {@code ownerType}.
   *
   * @param ownerType owning entity class
   * @param fieldNames candidate attribute names
   * @return immutable-compatible list of visible attribute names
   */
  public List<String> filterVisibleFieldNames(
      final Class<?> ownerType, final List<String> fieldNames) {
    if (Objects.isNull(fieldNames)) {
      return List.of();
    }
    final List<String> visible = new ArrayList<>(fieldNames.size());
    for (final String fieldName : fieldNames) {
      if (fieldSecurityMaskingHelper.canCallerViewField(ownerType, fieldName)) {
        visible.add(fieldName);
      }
    }
    return visible;
  }

  /**
   * Filters relationship metadata and nested target scalar fields against active caller visibility.
   *
   * @param entityClass owning entity class
   * @param relationships full cached relationship list
   * @return caller-scoped relationship list
   */
  public List<RelationshipMetadataDto> filterVisibleRelationships(
      final Class<?> entityClass, final List<RelationshipMetadataDto> relationships) {
    if (Objects.isNull(relationships)) {
      return List.of();
    }
    final List<RelationshipMetadataDto> visible = new ArrayList<>(relationships.size());
    for (final RelationshipMetadataDto relation : relationships) {
      if (!fieldSecurityMaskingHelper.canCallerViewField(entityClass, relation.getAttributeName())) {
        continue;
      }
      final Class<?> targetClass = resolveTargetEntityClass(relation.getTargetEntityName());
      final List<String> targetFields =
          resolveVisibleTargetFields(targetClass, relation.getFilterableTargetFields());
      visible.add(relation.toBuilder().filterableTargetFields(targetFields).build());
    }
    return visible;
  }

  /** Resolves target entity class from registered metamodel cache when available. */
  public Class<?> resolveTargetEntityClass(final String targetEntityName) {
    if (Objects.isNull(metadataIntrospectorHelper)) {
      return null;
    }
    if (Objects.isNull(targetEntityName)) {
      return null;
    }
    return metadataIntrospectorHelper.getAllRegisteredEntities().get(targetEntityName);
  }

  /** Filters target relationship scalar field names when the target entity class is known. */
  public List<String> resolveVisibleTargetFields(
      final Class<?> targetClass, final List<String> candidateFields) {
    if (Objects.isNull(targetClass)) {
      return candidateFields;
    }
    return filterVisibleFieldNames(targetClass, candidateFields);
  }
}
