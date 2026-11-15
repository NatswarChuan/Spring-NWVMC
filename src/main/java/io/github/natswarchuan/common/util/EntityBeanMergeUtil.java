package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import java.beans.PropertyDescriptor;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure stateless utility copying non-null entity attributes and extracting keyset pagination
 * cursors without framework dependencies.
 *
 * @author NatswarChuan
 * @version 0.0.1
 * @since 2026-11-15
 */
public final class EntityBeanMergeUtil {

  private EntityBeanMergeUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Extracts the UUIDv7 cursor identifier from the last record in the list.
   *
   * @param <E> entity type
   * @param records list of entity records
   * @return UUID string of the last record or {@code null} when empty
   */
  public static <E> String extractLastRecordCursorId(final List<E> records) {
    if (Objects.isNull(records)) {
      return null;
    }
    if (records.isEmpty()) {
      return null;
    }
    final E lastElement = records.get(records.size() - CommonConstant.ONE);
    if (lastElement instanceof BaseAuditEntity auditEntity) {
      return extractUuidString(auditEntity.getId());
    }
    return null;
  }

  /**
   * Converts a {@link UUID} instance to its string representation safely handling nulls.
   *
   * @param uuid target UUID
   * @return string representation or {@code null}
   */
  public static String extractUuidString(final UUID uuid) {
    if (Objects.isNull(uuid)) {
      return null;
    }
    return uuid.toString();
  }

  /**
   * Copies non-null properties from a source object into a managed target entity while preserving
   * identity and creation timestamps.
   *
   * @param <E> entity type
   * @param sourceEntity source entity containing updated fields
   * @param targetEntity managed target entity
   */
  public static <E> void mergeNonNullProperties(final E sourceEntity, final E targetEntity) {
    if (Objects.isNull(sourceEntity)) {
      return;
    }
    if (Objects.isNull(targetEntity)) {
      return;
    }
    for (final PropertyDescriptor descriptor :
        ReflectionMetadataCacheUtil.resolveAllPropertyDescriptors(sourceEntity.getClass())) {
      copySinglePropertyIfEligible(descriptor.getName(), sourceEntity, targetEntity);
    }
  }

  /**
   * Checks and copies a single non-null property from source to target.
   *
   * @param propName JavaBean property name
   * @param source source object
   * @param target target object
   */
  public static void copySinglePropertyIfEligible(
      final String propName, final Object source, final Object target) {
    if (isImmutableSystemProperty(propName)) {
      return;
    }
    if (!PureJavaBeanAccessorUtil.isReadableProperty(source, propName)) {
      return;
    }
    if (!PureJavaBeanAccessorUtil.isWritableProperty(target, propName)) {
      return;
    }
    final Object val = PureJavaBeanAccessorUtil.getPropertyValue(source, propName);
    if (Objects.nonNull(val)) {
      PureJavaBeanAccessorUtil.setPropertyValue(target, propName, val);
    }
  }

  /**
   * Checks whether a property name represents an immutable system attribute.
   *
   * @param propertyName attribute name
   * @return {@code true} if the property is class, id, deleted, or createdAt
   */
  public static boolean isImmutableSystemProperty(final String propertyName) {
    if (Objects.equals(propertyName, CommonConstant.PROPERTY_CLASS)) {
      return true;
    }
    if (Objects.equals(propertyName, CommonConstant.FIELD_ID)) {
      return true;
    }
    if (Objects.equals(propertyName, CommonConstant.FIELD_DELETED)) {
      return true;
    }
    return Objects.equals(propertyName, CommonConstant.FIELD_CREATED_AT);
  }
}

