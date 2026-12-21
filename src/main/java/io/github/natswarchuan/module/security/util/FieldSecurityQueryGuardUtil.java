package io.github.natswarchuan.module.security.util;

import io.github.natswarchuan.common.constant.CommonConstant;
import io.github.natswarchuan.common.util.ReflectionMetadataCacheUtil;
import io.github.natswarchuan.exception.AccessDeniedBusinessException;
import io.github.natswarchuan.module.security.helper.FieldSecurityMaskingHelper;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Collection;
import java.util.Objects;

/**
 * Pure stateless query guard preventing unauthorized filtering, sorting, or AI natural-language
 * predicate construction over fields restricted by {@code @FieldSecurity}, {@code @HumanPolicy},
 * or DB-RBAC field-mask policies.
 *
 * @author NatswarChuan
 * @version 0.1.2
 * @since 2026-12-08
 */
public final class FieldSecurityQueryGuardUtil {

  private FieldSecurityQueryGuardUtil() {
    throw new UnsupportedOperationException(CommonConstant.MSG_UTILITY_CLASS);
  }

  /**
   * Non-throwing check returning {@code true} when every segment of {@code fieldPath} is readable
   * by the active caller.
   *
   * @param maskingHelper active field-security helper (nullable in isolated unit tests)
   * @param rootClass root JPA entity class
   * @param fieldPath dot-separated attribute path
   * @return {@code true} when caller may read/search/filter every segment
   */
  public static boolean isFieldPathReadable(
      final FieldSecurityMaskingHelper maskingHelper,
      final Class<?> rootClass,
      final String fieldPath) {
    if (Objects.isNull(maskingHelper)) {
      return true;
    }
    if (Objects.isNull(rootClass)) {
      return true;
    }
    if (Objects.isNull(fieldPath)) {
      return false;
    }
    if (fieldPath.isBlank()) {
      return false;
    }
    final String[] segments = fieldPath.split(CommonConstant.DOT_REGEX);
    Class<?> currentClass = rootClass;
    for (final String segment : segments) {
      if (Objects.isNull(currentClass)) {
        return true;
      }
      if (!maskingHelper.canCallerViewField(currentClass, segment)) {
        return false;
      }
      currentClass = resolveNextSegmentClass(currentClass, segment);
    }
    return true;
  }

  /**
   * Asserts that every segment of {@code fieldPath} on {@code rootClass} is viewable by the caller.
   *
   * @param maskingHelper active field-security helper (nullable in isolated unit tests)
   * @param rootClass root JPA entity class
   * @param fieldPath dot-separated attribute path used in filter, search, or sort clauses
   */
  public static void assertFieldPathReadable(
      final FieldSecurityMaskingHelper maskingHelper,
      final Class<?> rootClass,
      final String fieldPath) {
    if (Objects.isNull(maskingHelper)) {
      return;
    }
    if (Objects.isNull(rootClass)) {
      return;
    }
    if (Objects.isNull(fieldPath)) {
      return;
    }
    if (fieldPath.isBlank()) {
      return;
    }
    traverseAndCheckSegments(maskingHelper, rootClass, fieldPath);
  }

  /** Walks dot-separated field segments sequentially, failing on any masked field segment. */
  public static void traverseAndCheckSegments(
      final FieldSecurityMaskingHelper maskingHelper,
      final Class<?> rootClass,
      final String fieldPath) {
    final String[] segments = fieldPath.split(CommonConstant.DOT_REGEX);
    Class<?> currentClass = rootClass;
    for (final String segment : segments) {
      if (Objects.isNull(currentClass)) {
        return;
      }
      if (!maskingHelper.canCallerViewField(currentClass, segment)) {
        throw new AccessDeniedBusinessException(currentClass.getSimpleName(), segment);
      }
      currentClass = resolveNextSegmentClass(currentClass, segment);
    }
  }

  /** Resolves the target class of an association field when traversing dot paths. */
  public static Class<?> resolveNextSegmentClass(
      final Class<?> currentClass, final String fieldName) {
    final Field field = ReflectionMetadataCacheUtil.resolveFieldByName(currentClass, fieldName);
    if (Objects.isNull(field)) {
      return null;
    }
    if (Collection.class.isAssignableFrom(field.getType())) {
      return unwrapCollectionElementType(field.getGenericType());
    }
    return field.getType();
  }

  /** Extracts the generic element type from a collection field when parameterized cleanly. */
  public static Class<?> unwrapCollectionElementType(final Type genericType) {
    if (!(genericType instanceof ParameterizedType pt)) {
      return null;
    }
    final Type[] args = pt.getActualTypeArguments();
    if (args.length == CommonConstant.ZERO) {
      return null;
    }
    if (args[CommonConstant.ZERO] instanceof Class<?> clazz) {
      return clazz;
    }
    return null;
  }

  /**
   * Returns whether an entity field may participate in AI natural-language predicate synthesis.
   *
   * @param maskingHelper optional field-security helper
   * @param entityClass target entity class
   * @param fieldName attribute name
   * @return {@code true} when caller is allowed to view/filter on {@code fieldName}
   */
  public static boolean canQueryAiField(
      final FieldSecurityMaskingHelper maskingHelper,
      final Class<?> entityClass,
      final String fieldName) {
    if (Objects.isNull(maskingHelper)) {
      return true;
    }
    return maskingHelper.canCallerViewField(entityClass, fieldName);
  }
}
