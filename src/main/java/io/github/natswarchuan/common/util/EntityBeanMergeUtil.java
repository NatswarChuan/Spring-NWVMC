package io.github.natswarchuan.common.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.constant.DatabaseSchemaConstant;
import io.github.natswarchuan.common.constant.ErrorConstant;
import io.github.natswarchuan.common.entity.BaseAuditEntity;
import io.github.natswarchuan.exception.ConflictBusinessException;
import io.github.natswarchuan.module.security.constant.TenantConstant;
import java.beans.PropertyDescriptor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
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
    assertOptimisticLockVersionMatch(sourceEntity, targetEntity);
    for (final PropertyDescriptor descriptor :
        ReflectionMetadataCacheUtil.resolveAllPropertyDescriptors(sourceEntity.getClass())) {
      copySinglePropertyIfEligible(descriptor.getName(), sourceEntity, targetEntity);
    }
  }

  /**
   * Verifies optimistic lock {@code version} compatibility when caller supplies an explicit
   * version on update payloads, raising HTTP {@code 409 Conflict} on stale writes.
   *
   * @param <E> entity type
   * @param sourceEntity incoming payload entity
   * @param targetEntity managed entity loaded from database
   * @throws ConflictBusinessException when payload carries a stale optimistic lock version
   */
  public static <E> void assertOptimisticLockVersionMatch(
      final E sourceEntity, final E targetEntity) {
    if (!(sourceEntity instanceof BaseAuditEntity sourceAudit)) {
      return;
    }
    if (!(targetEntity instanceof BaseAuditEntity targetAudit)) {
      return;
    }
    if (Objects.isNull(sourceAudit.getVersion())) {
      return;
    }
    if (Objects.isNull(targetAudit.getVersion())) {
      return;
    }
    if (!Objects.equals(sourceAudit.getVersion(), targetAudit.getVersion())) {
      throw new ConflictBusinessException(
          DatabaseSchemaConstant.COL_VERSION, ErrorConstant.MSG_CONCURRENCY_CONFLICT);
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
    if (Objects.equals(propertyName, DatabaseSchemaConstant.COL_VERSION)) {
      return true;
    }
    if (Objects.equals(propertyName, TenantConstant.DEFAULT_TENANT_FIELD)) {
      return true;
    }
    return Objects.equals(propertyName, CommonConstant.FIELD_CREATED_AT);
  }

  /**
   * Resolves a positive keyset page size safely.
   *
   * @param requestedSize requested page size
   * @return positive page size
   */
  public static int resolveSafePageSize(final int requestedSize) {
    if (requestedSize <= CommonConstant.ZERO) {
      return CommonConstant.DEFAULT_PAGE_SIZE;
    }
    return requestedSize;
  }

  /**
   * Resolves effective keyset cursor traversal direction ({@code ASC} or {@code DESC}).
   *
   * @param sortDirection incoming sort direction string
   * @return normalized sort direction string
   */
  public static String resolveKeysetDirection(final String sortDirection) {
    if (CommonConstant.SORT_DESC.equalsIgnoreCase(sortDirection)) {
      return CommonConstant.SORT_DESC;
    }
    return CommonConstant.SORT_ASC;
  }

  /**
   * Slices a {@code size + 1} probe result down to {@code requestedSize} elements when overflowed.
   *
   * @param <E> entity type
   * @param fetched raw probe results
   * @param requestedSize target slice size
   * @param hasNext whether more records remain beyond this slice
   * @return trimmed page content list
   */
  public static <E> List<E> sliceToPageSize(
      final List<E> fetched, final int requestedSize, final boolean hasNext) {
    if (!hasNext) {
      return fetched;
    }
    return new ArrayList<>(fetched.subList(CommonConstant.ZERO, requestedSize));
  }

  /**
   * Recursively extracts the parameterized domain entity type from a controller interface or any
   * inherited capability interface.
   *
   * @param <T> expected entity class type
   * @param controllerInterface controller interface class
   * @return resolved entity {@link Class} or {@code null}
   */
  public static <T> Class<T> resolveGenericEntityFromHierarchy(
      final Class<?> controllerInterface) {
    if (Objects.isNull(controllerInterface)) {
      return null;
    }
    for (final Type genericInterface : controllerInterface.getGenericInterfaces()) {
      final Class<T> direct = extractFirstClassArgumentFromType(genericInterface);
      if (Objects.nonNull(direct)) {
        return direct;
      }
      final Class<T> nested = traverseParentGenericInterface(genericInterface);
      if (Objects.nonNull(nested)) {
        return nested;
      }
    }
    return null;
  }

  /**
   * Extracts the first concrete {@link Class} type argument from a generic super-interface.
   *
   * @param <T> expected entity class type
   * @param genericType generic interface type
   * @return resolved entity {@link Class} or {@code null}
   */
  @SuppressWarnings(CommonConstant.SUPPRESS_UNCHECKED)
  public static <T> Class<T> extractFirstClassArgumentFromType(final Type genericType) {
    if (!(genericType instanceof ParameterizedType parameterizedType)) {
      return null;
    }
    final Type[] actualTypeArguments = parameterizedType.getActualTypeArguments();
    if (actualTypeArguments.length <= CommonConstant.ZERO) {
      return null;
    }
    final Type firstArg = actualTypeArguments[CommonConstant.ZERO];
    if (firstArg instanceof Class<?> clazz) {
      return (Class<T>) clazz;
    }
    return null;
  }

  /**
   * Continues recursive resolution along parent super-interfaces when immediate interface is not
   * directly parameterized with the entity class.
   *
   * @param <T> expected entity class type
   * @param genericType super-interface type descriptor
   * @return resolved entity {@link Class} or {@code null}
   */
  public static <T> Class<T> traverseParentGenericInterface(final Type genericType) {
    if (genericType instanceof Class<?> parentInterface) {
      return resolveGenericEntityFromHierarchy(parentInterface);
    }
    if (!(genericType instanceof ParameterizedType parameterizedType)) {
      return null;
    }
    if (!(parameterizedType.getRawType() instanceof Class<?> rawInterface)) {
      return null;
    }
    return resolveGenericEntityFromHierarchy(rawInterface);
  }
}

