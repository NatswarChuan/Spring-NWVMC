package io.github.natswarchuan.subresource.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.common.util.JpaProxyUnwrapUtil;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.exception.SubResourceNotFoundException;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import java.lang.reflect.Field;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Pure stateless security and structural traversal guard preventing scalar attribute exposure and
 * soft-deleted entity leakage during nested sub-resource navigation.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class SubResourceSecurityGuardUtil {

  private SubResourceSecurityGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Ensures a sub-resource path segment addresses a genuine navigable relation or nested object
   * rather than a scalar attribute ({@code String}, {@code Number}, {@code UUID}, {@code Enum},
   * {@code Temporal}), and enforces JPA association annotations on {@link Entity} classes.
   *
   * @param target resolved parent object instance
   * @param fieldName resolved JavaBean field name matching the URL segment
   */
  public static void assertTraversableAssociation(final Object target, final String fieldName) {
    if (Objects.isNull(target)) {
      return;
    }
    final Class<?> targetClass = JpaProxyUnwrapUtil.resolveRealEntityClass(target);
    final Field field = ReflectionMetadataCacheUtil.resolveFieldByName(targetClass, fieldName);
    if (Objects.isNull(field)) {
      return;
    }
    if (isScalarFieldType(field.getType())) {
      throw new SubResourceNotFoundException(targetClass.getSimpleName(), fieldName);
    }
    if (!targetClass.isAnnotationPresent(Entity.class)) {
      return;
    }
    if (!isJpaAssociationField(field)) {
      throw new SubResourceNotFoundException(targetClass.getSimpleName(), fieldName);
    }
  }

  /** Checks whether {@code type} represents a non-traversable scalar attribute type. */
  public static boolean isScalarFieldType(final Class<?> type) {
    if (type.isPrimitive()) {
      return true;
    }
    if (type.isEnum()) {
      return true;
    }
    if (CharSequence.class.isAssignableFrom(type)) {
      return true;
    }
    if (Number.class.isAssignableFrom(type)) {
      return true;
    }
    if (isTemporalOrValueType(type)) {
      return true;
    }
    return false;
  }

  /** Checks additional scalar JDK value classes forbidden from sub-resource traversal. */
  public static boolean isTemporalOrValueType(final Class<?> type) {
    if (UUID.class.isAssignableFrom(type)) {
      return true;
    }
    if (Boolean.class.equals(type)) {
      return true;
    }
    if (Character.class.equals(type)) {
      return true;
    }
    if (Temporal.class.isAssignableFrom(type)) {
      return true;
    }
    return Date.class.isAssignableFrom(type);
  }

  /** Returns {@code true} only for explicit JPA structural association or embedded fields. */
  public static boolean isJpaAssociationField(final Field field) {
    if (field.isAnnotationPresent(OneToMany.class)) {
      return true;
    }
    if (field.isAnnotationPresent(ManyToMany.class)) {
      return true;
    }
    if (field.isAnnotationPresent(OneToOne.class)) {
      return true;
    }
    if (field.isAnnotationPresent(ManyToOne.class)) {
      return true;
    }
    if (field.isAnnotationPresent(ElementCollection.class)) {
      return true;
    }
    return field.isAnnotationPresent(Embedded.class);
  }

  /** Returns {@code true} when {@code candidate} extends {@link BaseAuditEntity} and is deleted. */
  public static boolean isSoftDeletedEntity(final Object candidate) {
    if (candidate instanceof BaseAuditEntity auditEntity) {
      return Boolean.TRUE.equals(auditEntity.getDeleted());
    }
    return false;
  }

  /** Filters soft-deleted elements out of resolved sub-resource collections safely. */
  public static List<Object> filterActiveElements(final Collection<?> rawCollection) {
    final List<Object> active = new ArrayList<>();
    if (Objects.isNull(rawCollection)) {
      return active;
    }
    for (final Object element : rawCollection) {
      if (!isSoftDeletedEntity(element)) {
        active.add(element);
      }
    }
    return active;
  }

  /** Rejects nested sub-resource paths exceeding {@link io.github.natswarchuan.common.constant.BatchCopyConstant#MAX_SUBRESOURCE_DEPTH}. */
  public static void assertDepthWithinLimit(final int depth) {
    if (depth > io.github.natswarchuan.common.constant.BatchCopyConstant.MAX_SUBRESOURCE_DEPTH) {
      throw new io.github.natswarchuan.exception.InvalidParameterException(
          io.github.natswarchuan.common.constant.BatchCopyConstant.ERR_SUBRESOURCE_DEPTH_EXCEEDED,
          String.valueOf(depth));
    }
  }

  /** Rejects expanded sub-resource collections exceeding {@link io.github.natswarchuan.common.constant.BatchCopyConstant#MAX_SUBRESOURCE_COLLECTION_SIZE}. */
  public static void assertCollectionSizeWithinLimit(final int size) {
    if (size > io.github.natswarchuan.common.constant.BatchCopyConstant.MAX_SUBRESOURCE_COLLECTION_SIZE) {
      throw new io.github.natswarchuan.exception.InvalidParameterException(
          io.github.natswarchuan.common.constant.BatchCopyConstant.ERR_SUBRESOURCE_SIZE_EXCEEDED,
          String.valueOf(size));
    }
  }
}
